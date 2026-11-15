package com.xuanchen.api.job;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xuanchen.api.entity.ApiCollect;
import com.xuanchen.api.entity.ApiSchedule;
import com.xuanchen.api.mapper.ApiCollectMapper;
import com.xuanchen.api.mapper.ApiScheduleMapper;
import com.xuanchen.common.job.JobProperties;
import com.xuanchen.common.job.entity.SysJob;
import com.xuanchen.common.job.mapper.SysJobMapper;
import com.xuanchen.common.utils.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * P2 业务任务镜像同步：api_schedule / api_collect 每行业务任务在 sys_job 建镜像行
 * （job_code={@code apiSchedule:<id>} / {@code apiCollect:<id>}，job_type=2，
 * handler=apiScheduleTask / apiCollectTask，params={"taskId":"..."}），
 * 由统一 tick 直驱，获得统一的执行台账 / 重试 / 死信 / 告警视图。
 *
 * <p>双写挂点：scheduleSave / scheduleDelete、saveTask / deleteTask / replay / revive。
 * 原表保留业务字段（游标、位号、重试配置），页面不动。
 *
 * <p>灰度切换（xuanchen.job.business-mirror，启动时 reconcile）：
 * <ul>
 *   <li>true：全量业务行 upsert 镜像（cron/启停以业务表为准）+ 孤儿镜像清理 + 扫描器行禁用；
 *       代码层扫描器 execute() 亦有互斥检查，双保险防双跑；</li>
 *   <li>false：全部镜像行置 enabled=0（保留行便于回看历史日志），扫描器驱动（P1 行为）。</li>
 * </ul>
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Slf4j
@Component
@Order(2) // 必须在 JobRegistry(@Order(1)) 之后：reconcile 需基于已注册的扫描器行做启停校准
public class ApiJobMirrorSync implements ApplicationRunner {

    public static final String SCHEDULE_PREFIX = "apiSchedule:";
    public static final String COLLECT_PREFIX = "apiCollect:";

    /** 扫描器 jobCode（镜像模式下禁用其 sys_job 行） */
    private static final String SCAN_SCHEDULE = "apiScheduleScan";
    private static final String SCAN_COLLECT = "apiCollectScan";

    private final SysJobMapper jobMapper;
    private final JobProperties props;
    private final ApiScheduleMapper scheduleMapper;
    private final ApiCollectMapper collectMapper;

    public ApiJobMirrorSync(SysJobMapper jobMapper, JobProperties props,
                            ApiScheduleMapper scheduleMapper, ApiCollectMapper collectMapper) {
        this.jobMapper = jobMapper;
        this.props = props;
        this.scheduleMapper = scheduleMapper;
        this.collectMapper = collectMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        reconcile();
    }

    // ---------------- 双写挂点（页面保存 / 删除 / 死信重置后调用） ----------------

    /** api_schedule 保存 / 启停后同步镜像行（mirror 关闭时 no-op） */
    public void syncSchedule(ApiSchedule row) {
        if (!props.isBusinessMirror() || row == null || row.getId() == null) {
            return;
        }
        upsert(SCHEDULE_PREFIX + row.getId(), "接口定时采集 " + row.getApiCode(),
                "apiScheduleTask", row.getCron(), row.getEnabled(), row.getId(),
                row.getNextRunTime(), row.getRemark());
    }

    /** api_schedule 删除后删除镜像行（无论开关，避免残留孤儿） */
    public void removeSchedule(String id) {
        remove(SCHEDULE_PREFIX + id);
    }

    /** api_collect 保存 / 启停后同步镜像行（mirror 关闭时 no-op） */
    public void syncCollect(ApiCollect row) {
        if (!props.isBusinessMirror() || row == null || row.getId() == null) {
            return;
        }
        upsert(COLLECT_PREFIX + row.getId(), "采集任务 " + row.getName(),
                "apiCollectTask", row.getCron(), row.getEnabled(), row.getId(),
                row.getNextRunTime(), row.getRemark());
    }

    /** api_collect 删除后删除镜像行（无论开关，避免残留孤儿） */
    public void removeCollect(String id) {
        remove(COLLECT_PREFIX + id);
    }

    /** 业务层死信重置（replay / revive）后同步恢复镜像死信并立即排一次（mirror 模式） */
    public void reviveCollect(String id) {
        if (!props.isBusinessMirror() || id == null || id.isBlank()) {
            return;
        }
        jobMapper.update(null, new UpdateWrapper<SysJob>()
                .eq("job_code", COLLECT_PREFIX + id)
                .set("dead_flag", 0).set("fail_count", 0).set("dead_time", null)
                .set("next_run_time", LocalDateTime.now()).set("update_time", LocalDateTime.now()));
    }

    // ---------------- 启动全量校准 ----------------

    /**
     * 启动 reconcile：按 businessMirror 开关在「扫描器驱动」与「镜像直驱」间校准 sys_job。
     * 依赖 JobRegistry(@Order(1)) 先完成注册（本类 @Order(2)）；扫描器 execute() 另有一层开关互斥，双保险防双跑。
     */
    public void reconcile() {
        if (!props.isEnabled()) {
            return;
        }
        if (props.isBusinessMirror()) {
            mirrorOn();
        } else {
            mirrorOff();
        }
    }

    private void mirrorOn() {
        List<ApiSchedule> schedules = scheduleMapper.selectList(null);
        for (ApiSchedule row : schedules) {
            upsert(SCHEDULE_PREFIX + row.getId(), "接口定时采集 " + row.getApiCode(),
                    "apiScheduleTask", row.getCron(), row.getEnabled(), row.getId(),
                    row.getNextRunTime(), row.getRemark());
        }
        List<ApiCollect> collects = collectMapper.selectList(null);
        for (ApiCollect row : collects) {
            upsert(COLLECT_PREFIX + row.getId(), "采集任务 " + row.getName(),
                    "apiCollectTask", row.getCron(), row.getEnabled(), row.getId(),
                    row.getNextRunTime(), row.getRemark());
        }
        deleteOrphans(SCHEDULE_PREFIX, schedules.stream().map(ApiSchedule::getId).toList());
        deleteOrphans(COLLECT_PREFIX, collects.stream().map(ApiCollect::getId).toList());
        // 扫描器行禁用（镜像模式由镜像行直驱；扫描器 execute() 亦有互斥检查）
        int disabled = jobMapper.update(null, new UpdateWrapper<SysJob>()
                .in("job_code", SCAN_SCHEDULE, SCAN_COLLECT)
                .set("enabled", 0).set("update_time", LocalDateTime.now()));
        if (disabled < 2) {
            log.warn("[JOB] 镜像模式仅禁用 {} 条扫描器行（预期 2），请检查 sys_job 是否已初始化扫描器行", disabled);
        }
        log.info("[JOB] 镜像模式校准完成：schedule={} collect={} 扫描器行禁用 {} 条",
                schedules.size(), collects.size(), disabled);
    }

    private void mirrorOff() {
        // 全部镜像行置停用（保留行便于回看历史日志）
        int off = jobMapper.update(null, new UpdateWrapper<SysJob>()
                .and(w -> w.likeRight("job_code", SCHEDULE_PREFIX).or().likeRight("job_code", COLLECT_PREFIX))
                .set("enabled", 0));
        // 🔴 回退必须显式恢复扫描器行：mirrorOn 曾把它们置 enabled=0，而 JobRegistry 仅补插不覆盖，
        //    若此处不恢复，从 true 切回 false 后两条 5s 业务任务将永久停跑。
        LocalDateTime now = LocalDateTime.now();
        int on = jobMapper.update(null, new UpdateWrapper<SysJob>()
                .in("job_code", SCAN_SCHEDULE, SCAN_COLLECT)
                .set("enabled", 1).set("dead_flag", 0).set("fail_count", 0)
                .set("next_run_time", now).set("update_time", now));
        log.info("[JOB] 扫描器模式校准完成：镜像行停用 {} 条，扫描器行恢复 {} 条", off, on);
    }

    // ---------------- 内部工具 ----------------

    private void upsert(String jobCode, String jobName, String handler, String cron,
                        Integer enabled, String taskId, LocalDateTime nextRunTime, String remark) {
        LocalDateTime now = LocalDateTime.now();
        SysJob existing = jobMapper.selectOne(new QueryWrapper<SysJob>().eq("job_code", jobCode));
        int on = enabled == null || enabled == 1 ? 1 : 0;
        if (existing == null) {
            SysJob job = new SysJob();
            job.setJobCode(jobCode);
            job.setJobName(jobName);
            job.setJobGroup("api");
            job.setJobType(2);
            job.setHandler(handler);
            job.setParams(toParams(taskId));
            job.setCron(cron);
            job.setEnabled(on);
            job.setAllowConcurrent(0);
            job.setLockTtlSeconds(600);
            job.setTimeoutSeconds(600);
            job.setRetryMax(3);
            job.setRetryBackoffSeconds(300);
            job.setMisfirePolicy(1);
            job.setNextRunTime(nextRunTime == null ? now : nextRunTime);
            job.setFailCount(0);
            job.setDeadFlag(0);
            job.setOwner("admin");
            job.setRemark(remark);
            job.setDelFlag(0);
            job.setCreateBy("admin");
            job.setCreateTime(now);
            jobMapper.insert(job);
        } else {
            // 同步调度视图：名称/cron/启停/params 以业务表为准；
            // 不动 fail_count / dead_flag / next_run_time（由调度器与运维操作推进）
            jobMapper.update(null, new UpdateWrapper<SysJob>()
                    .eq("id", existing.getId())
                    .set("job_name", jobName).set("cron", cron).set("enabled", on)
                    .set("params", toParams(taskId)).set("update_time", now));
        }
    }

    private void remove(String jobCode) {
        jobMapper.delete(new QueryWrapper<SysJob>().eq("job_code", jobCode));
    }

    /** 清理孤儿镜像：job_code 前缀匹配但业务行已不存在 */
    private void deleteOrphans(String prefix, List<String> validIds) {
        QueryWrapper<SysJob> qw = new QueryWrapper<SysJob>().likeRight("job_code", prefix);
        if (validIds.isEmpty()) {
            jobMapper.delete(qw);
            return;
        }
        qw.notIn("job_code", validIds.stream().map(prefix::concat).toList());
        jobMapper.delete(qw);
    }

    private String toParams(String taskId) {
        return JsonUtils.toJson(Map.of("taskId", taskId));
    }
}
