package com.xuanchen.common.job.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.common.job.entity.LogJob;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * log_job 持久层。
 *
 * <p>自定义 SQL 统一放在同包 {@code mapper/xml/LogJobMapper.xml}。</p>
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Mapper
public interface LogJobMapper extends BaseMapper<LogJob> {

    /**
     * 执行耗时看板：近 N 天按任务聚合执行次数 / 成功 / 失败（含超时）/ 平均与最大耗时。
     * 返回列：job_code, total, success, fail, avg_ms, max_ms。
     */
    List<Map<String, Object>> selectStats(@Param("since") LocalDateTime since);
}
