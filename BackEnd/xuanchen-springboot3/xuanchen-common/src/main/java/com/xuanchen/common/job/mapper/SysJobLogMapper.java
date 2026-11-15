package com.xuanchen.common.job.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.common.job.entity.SysJobLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * sys_job_log 持久层。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Mapper
public interface SysJobLogMapper extends BaseMapper<SysJobLog> {

    /**
     * 执行耗时看板：近 N 天按任务聚合执行次数 / 成功 / 失败（含超时）/ 平均与最大耗时。
     * 返回列：job_code, total, success, fail, avg_ms, max_ms。
     */
    @Select("SELECT job_code, COUNT(*) AS total, "
            + "SUM(CASE WHEN CASE WHEN status = 1 THEN 1 ELSE 0 END THEN 1 ELSE 0 END) AS success, "
            + "SUM(CASE WHEN status IN (2, 3) THEN 1 ELSE 0 END) AS fail, "
            + "COALESCE(ROUND(AVG(duration_ms)), 0) AS avg_ms, "
            + "COALESCE(MAX(duration_ms), 0) AS max_ms "
            + "FROM sys_job_log WHERE create_time >= #{since} "
            + "GROUP BY job_code ORDER BY total DESC")
    List<Map<String, Object>> selectStats(java.time.LocalDateTime since);
}
