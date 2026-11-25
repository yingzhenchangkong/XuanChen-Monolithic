package com.xuanchen.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.entity.AiQuota;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * AI 配额 Mapper。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Mapper
public interface AiQuotaMapper extends BaseMapper<AiQuota> {

    /** 汇总：时间起点以来的活跃用户数、已用总数、记录数 */
    Map<String, Object> summarySince(@Param("begin") String begin);

    /** 今日汇总（today 由 Java 侧传入，避免数据库侧日期格式化函数（方言差异）） */
    Map<String, Object> todaySummary(@Param("today") String today);

    /** 按天趋势 */
    List<Map<String, Object>> trendSince(@Param("begin") String begin);

    /** 用户用量 TOP */
    List<Map<String, Object>> userTopSince(@Param("begin") String begin, @Param("limit") int limit);

    /**
     * 原子扣减一次当日额度：不限量（dailyLimit&lt;=0）恒成功；限量时仅当仍有余额才 +1。
     * <p>单条 UPDATE 条件更新，天然并发安全（替代应用层锁，多实例亦正确）。</p>
     *
     * @return 受影响行数：1=扣减成功放行；0=当日无记录或已达上限
     */
    int consumeAtomic(@Param("username") String username, @Param("quotaDate") String quotaDate,
                      @Param("dailyLimit") int dailyLimit, @Param("ruleScope") String ruleScope,
                      @Param("now") LocalDateTime now);

    /**
     * 失败退额：used_count 原子减一（CASE 保证不小于 0）。
     *
     * @return 受影响行数：1=退额成功；0=当日无记录（无需退）
     */
    int refundAtomic(@Param("username") String username, @Param("quotaDate") String quotaDate,
                     @Param("now") LocalDateTime now);

    /** 读取限额覆盖配置值（sys_config；该键由 ai 模块自管，不经 system 缓存服务） */
    String selectConfigValue(@Param("configKey") String configKey);

    /** 更新限额覆盖配置值 */
    int updateConfigValue(@Param("configKey") String configKey, @Param("configValue") String configValue,
                          @Param("operator") String operator, @Param("now") LocalDateTime now);

    /** 新增限额覆盖配置（键不存在时补插一行） */
    int insertConfig(@Param("id") String id, @Param("configName") String configName,
                     @Param("configDescription") String configDescription, @Param("configKey") String configKey,
                     @Param("configValue") String configValue, @Param("configType") int configType,
                     @Param("orderNo") int orderNo, @Param("operator") String operator,
                     @Param("now") LocalDateTime now);
}
