package com.xuanchen.monitor.server.controller;

import com.xuanchen.common.entity.Result;
import com.xuanchen.monitor.server.entity.DiskInfoVO;
import com.xuanchen.monitor.server.entity.ServerInfoVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import oshi.SystemInfo;
import oshi.hardware.*;
import oshi.software.os.OperatingSystem;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 控制器-->性能监控
 *
 * @author XuanChen
 * @date 2026-02-02
 */
@RestController
@RequestMapping("/monitor/server")
@PreAuthorize("hasRole('admin')")
public class ServerController {

    /**
     * CPU 采样专用单线程池（守护线程，不阻塞 JVM 退出）。
     * 采样放在后台每秒一次，HTTP 请求只读快照，避免每次监控请求都占住一个 Tomcat 线程 sleep 1 秒。
     */
    private static final ScheduledExecutorService CPU_SAMPLER_EXECUTOR = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "xc-cpu-sampler");
        t.setDaemon(true);
        return t;
    });
    private static volatile CpuSampler cpuSampler;

    private static CpuSampler ensureCpuSampler() {
        CpuSampler sampler = cpuSampler;
        if (sampler == null) {
            synchronized (ServerController.class) {
                sampler = cpuSampler;
                if (sampler == null) {
                    CentralProcessor processor = new SystemInfo().getHardware().getProcessor();
                    sampler = new CpuSampler(processor);
                    // 首次采样延迟 1 秒（需与基线 tick 有间隔），之后每秒刷新
                    CPU_SAMPLER_EXECUTOR.scheduleWithFixedDelay(sampler, 1, 1, TimeUnit.SECONDS);
                    cpuSampler = sampler;
                }
            }
        }
        return sampler;
    }

    /**
     * CPU 使用率采样器：维护上一次 tick 基线，每秒按差值计算 使用/系统/空闲 三项口径一致的快照。
     */
    private static final class CpuSampler implements Runnable {
        private final CentralProcessor processor;
        private volatile long[] prevTicks;
        private volatile String used = "0.00";
        private volatile String sys = "0.00";
        private volatile String free = "0.00";

        CpuSampler(CentralProcessor processor) {
            this.processor = processor;
            this.prevTicks = processor.getSystemCpuLoadTicks();
        }

        @Override
        public void run() {
            try {
                long[] ticks = processor.getSystemCpuLoadTicks();
                long total = 0;
                long sysTick = 0;
                long idleTick = 0;
                for (CentralProcessor.TickType type : CentralProcessor.TickType.values()) {
                    long delta = ticks[type.getIndex()] - prevTicks[type.getIndex()];
                    if (delta < 0) {
                        delta = 0;
                    }
                    total += delta;
                    if (type == CentralProcessor.TickType.SYSTEM) {
                        sysTick = delta;
                    } else if (type == CentralProcessor.TickType.IDLE) {
                        idleTick = delta;
                    }
                }
                prevTicks = ticks;
                double usedRatio = total > 0 ? (double) (total - idleTick) / total : 0;
                double sysRatio = total > 0 ? (double) sysTick / total : 0;
                double freeRatio = total > 0 ? (double) idleTick / total : 0;
                used = String.format(Locale.ROOT, "%.2f", usedRatio * 100);
                sys = String.format(Locale.ROOT, "%.2f", sysRatio * 100);
                free = String.format(Locale.ROOT, "%.2f", freeRatio * 100);
            } catch (Exception e) {
                // 单次采样失败保留上一次快照，不影响监控接口
            }
        }
    }

    @GetMapping("/info")
    public Result<ServerInfoVO> getServerInfo() {
        ServerInfoVO serverInfo = getServerDetailInfo();
        return Result.success(serverInfo);
    }

    private ServerInfoVO getServerDetailInfo() {
        ServerInfoVO serverInfo = new ServerInfoVO();
        // 创建系统信息实例
        SystemInfo systemInfo = new SystemInfo();
        // 获取操作系统信息
        OperatingSystem os = systemInfo.getOperatingSystem();
        HardwareAbstractionLayer hardware = systemInfo.getHardware();
        // 设置CPU信息（读后台采样快照，请求线程零阻塞）
        setCpuInfo(serverInfo, hardware);
        // 设置内存信息
        setMemoryInfo(serverInfo, hardware);
        // 设置JVM信息
        setJvmInfo(serverInfo);
        // 设置系统信息
        setSysInfo(serverInfo, os);
        // 设置磁盘信息
        setDiskInfo(serverInfo, hardware);
        return serverInfo;
    }

    // 设置CPU信息（读采样器快照，计算逻辑见 CpuSampler）
    private void setCpuInfo(ServerInfoVO serverInfo, HardwareAbstractionLayer hardware) {
        CpuSampler sampler = ensureCpuSampler();
        serverInfo.setCpuNum(hardware.getProcessor().getLogicalProcessorCount());
        serverInfo.setCpuUsed(sampler.used);
        serverInfo.setCpuSys(sampler.sys);
        serverInfo.setCpuFree(sampler.free);
    }

    // 设置内存信息
    private void setMemoryInfo(ServerInfoVO serverInfo, HardwareAbstractionLayer hardware) {
        GlobalMemory memory = hardware.getMemory();
        long totalMemory = memory.getTotal();
        long usedMemory = totalMemory - memory.getAvailable();

        serverInfo.setTotalMem(totalMemory / (1024 * 1024 * 1024)); // GB
        serverInfo.setUsedMem(usedMemory / (1024 * 1024 * 1024));
        serverInfo.setFreeMem((totalMemory - usedMemory) / (1024 * 1024 * 1024));
        serverInfo.setMemUsage(String.format(Locale.ROOT, "%.2f", (double) usedMemory / totalMemory * 100));
    }

    // 设置JVM信息
    private void setJvmInfo(ServerInfoVO serverInfo) {
        Properties props = System.getProperties();
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;

        serverInfo.setJvmTotal(totalMemory / (1024 * 1024));
        serverInfo.setJvmMax(maxMemory / (1024 * 1024));
        serverInfo.setJvmFree(freeMemory / (1024 * 1024));
        serverInfo.setJvmUsed(usedMemory / (1024 * 1024));
        serverInfo.setJvmUsage(String.format(Locale.ROOT, "%.2f", (double) usedMemory / totalMemory * 100));
        serverInfo.setJvmName(props.getProperty("java.vm.name"));
        serverInfo.setJvmVersion(props.getProperty("java.version"));
    }

    // 设置系统信息
    private void setSysInfo(ServerInfoVO serverInfo, OperatingSystem os) {
        serverInfo.setOsName(os.getBitness() + "-bit " + os.toString());
        serverInfo.setComputerName(System.getenv().getOrDefault("COMPUTERNAME", "Unknown"));
        serverInfo.setUserDir(System.getProperty("user.dir"));
    }

    // 设置磁盘信息：物理磁盘汇总（scope=disk）+ 各挂载分区明细（scope=partition）
    private void setDiskInfo(ServerInfoVO serverInfo, HardwareAbstractionLayer hardware) {
        List<HWDiskStore> diskStores = hardware.getDiskStores();
        List<DiskInfoVO> diskInfos = new ArrayList<>();
        long GB = 1024 * 1024 * 1024;

        for (HWDiskStore disk : diskStores) {
            // 1、物理磁盘汇总行（保留读写统计，口径=该盘所有已挂载分区之和）
            DiskInfoVO diskInfo = new DiskInfoVO();
            diskInfo.setScope("disk");
            diskInfo.setName(disk.getName());
            diskInfo.setRead(disk.getReadBytes());
            diskInfo.setWrite(disk.getWriteBytes());
            diskInfo.setReadCount(disk.getReads());
            diskInfo.setWriteCount(disk.getWrites());

            // 2、逐个已挂载分区生成明细行；同时累加到物理盘汇总（原先多分区互相覆盖，只留下最后一个分区数据）
            long total = 0;
            long free = 0;
            List<HWPartition> partitions = disk.getPartitions();
            for (HWPartition partition : partitions) {
                String mount = partition.getMountPoint();
                if (mount == null || mount.isEmpty()) {
                    continue;
                }
                File f = new File(mount);
                if (!f.exists()) {
                    continue;
                }
                long partitionTotal = f.getTotalSpace();
                if (partitionTotal <= 0) {
                    continue;
                }
                long partitionFree = f.getFreeSpace();
                total += partitionTotal;
                free += partitionFree;

                DiskInfoVO part = new DiskInfoVO();
                part.setScope("partition");
                part.setName(partition.getName());
                part.setPath(mount);
                part.setType(partition.getType());
                part.setTotal(partitionTotal / GB);
                part.setFree(partitionFree / GB);
                part.setUsed((partitionTotal - partitionFree) / GB);
                part.setUsage(String.format(Locale.ROOT, "%.2f", (double) (partitionTotal - partitionFree) / partitionTotal * 100));
                diskInfos.add(part);
            }
            if (total > 0) {
                long used = total - free;
                diskInfo.setTotal(total / GB);
                diskInfo.setFree(free / GB);
                diskInfo.setUsed(used / GB);
                diskInfo.setUsage(String.format(Locale.ROOT, "%.2f", (double) used / total * 100));
            }
            diskInfos.add(diskInfo);
        }
        serverInfo.setDiskInfos(diskInfos);
    }
}
