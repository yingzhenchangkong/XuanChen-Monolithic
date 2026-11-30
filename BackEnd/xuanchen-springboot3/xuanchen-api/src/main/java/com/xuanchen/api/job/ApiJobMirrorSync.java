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
 *   <li>true：全量业务行 upsert 镜像（cron/启停以业务表为准）+ 孤儿镜像清理；
 *       扫描器行由 JobDispatcher 按 mirror-scan-codes 在派发阶段跳过，代码层 execute() 亦有互斥检查，双保险防双跑；</li>
 *   <li>false：全部镜像行置 enabled=0（保留行便于回看历史日志），扫描器驱动（P1 行为）。</li>
 * </ul>
 *
 * <p>🔴 启动校准不改动系统任务与扫描器行的 enabled：启停状态以运维在页面的操作为准，
 * 若每次重启都被校准确认一遍，就会出现「停用全部任务后重启、部分任务又被启用」的假象。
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

    /** 扫描器 jobCode 常量已移交 JobProperties.mirrorScanCodes（Dispatcher 派发阶段跳过） */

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
        // api_schedule 无业务级 retry 配置，沿用调度中心默认值
        upsert(SCHEDULE_PREFIX + row.getId(), "接口定时采集 " + row.getApiCode(),
                "apiScheduleTask", row.getCron(), row.getEnabled(), row.getId(),
                row.getNextRunTime(), row.getRemark(), null, null);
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
                row.getNextRunTime(), row.getRemark(), row.getRetryMax(), row.getRetryBackoff());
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
                    row.getNextRunTime(), row.getRemark(), null, null);
        }
        List<ApiCollect> collects = collectMapper.selectList(null);
        for (ApiCollect row : collects) {
            upsert(COLLECT_PREFIX + row.getId(), "采集任务 " + row.getName(),
                    "apiCollectTask", row.getCron(), row.getEnabled(), row.getId(),
                    row.getNextRunTime(), row.getRemark(), row.getRetryMax(), row.getRetryBackoff());
        }
        deleteOrphans(SCHEDULE_PREFIX, schedules.stream().map(ApiSchedule::getId).toList());
        deleteOrphans(COLLECT_PREFIX, collects.stream().map(ApiCollect::getId).toList());
        // 不再改动扫描器行的 enabled：镜像模式下由 Dispatcher 按 mirror-scan-codes 派发阶段跳过，
        // 用户手动停用/启用的状态在重启后保持不变。
        log.info("[JOB] 镜像模式校准完成：schedule={} collect={}（扫描器行由 Dispatcher 跳过）",
                schedules.size(), collects.size());
    }

    private void mirrorOff() {
        // 镜像行置停用（保留行便于回看历史日志）；扫描器行不动——其 enabled 由用户在页面控制，
        // 重启不再强制恢复，避免「停用全部任务后重启又被启用」。
        int off = jobMapper.update(null, new UpdateWrapper<SysJob>()
                .and(w -> w.likeRight("job_code", SCHEDULE_PREFIX).or().likeRight("job_code", COLLECT_PREFIX))
                .set("enabled", 0));
        log.info("[JOB] 扫描器模式校准完成：镜像行停用 {} 条", off);
    }

    // ---------------- 内部工具 ----------------

    /** 调度中心重试默认值（api_schedule 等无业务级配置的任务沿用） */
    private static final int DEFAULT_RETRY_MAX = 3;
    private static final int DEFAULT_RETRY_BACKOFF = 300;

    private void upsert(String jobCode, String jobName, String handler, String cron,
                        Integer enabled, String taskId, LocalDateTime nextRunTime, String remark,
                        Integer retryMax, Integer retryBackoff) {
        LocalDateTime now = LocalDateTime.now();
        SysJob existing = jobMapper.selectOne(new QueryWrapper<SysJob>().eq("job_code", jobCode));
        int on = enabled == null || enabled == 1 ? 1 : 0;
        // 业务级 retry 配置（api_collect）优先，缺省回落到调度中心默认，避免镜像层与业务层死信阈值不一致
        int rMax = retryMax != null ? retryMax : DEFAULT_RETRY_MAX;
        int rBackoff = retryBackoff != null ? retryBackoff : DEFAULT_RETRY_BACKOFF;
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
            job.setRetryMax(rMax);
            job.setRetryBackoffSeconds(rBackoff);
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
            // 同步调度视图：名称/cron/启停/params/retry 以业务表为准；
            // 不动 fail_count / dead_flag / next_run_time（由调度器与运维操作推进）
            jobMapper.update(null, new UpdateWrapper<SysJob>()
                    .eq("id", existing.getId())
                    .set("job_name", jobName).set("cron", cron).set("enabled", on)
                    .set("params", toParams(taskId))
                    .set("retry_max", rMax).set("retry_backoff_seconds", rBackoff)
                    .set("update_time", now));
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
