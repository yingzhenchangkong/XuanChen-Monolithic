package com.xuanchen.common.cache.mapper;

import com.xuanchen.common.cache.entity.ConfigItemVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 缓存基础件专用的只读元数据查询。
 *
 * <p>放在 common 是为了让 auth / system / masterdata 等互不依赖的模块都能复用同一份
 * 系统参数快照。SQL 全部是固定常量、无条件拼接，不接受任何 HTTP 入参作为表名或列名。
 * 由 {@code MyBatisPlusConfig} 的 {@code @MapperScan("com.xuanchen.**.mapper")} 注册。
 *
 * @author XuanChen
 */
@Repository
public interface CacheMetaMapper {

    /** 全量系统参数（含停用/已删除行，由消费方按需过滤） */
    List<ConfigItemVO> selectAllConfig();

    /** 单条系统参数，Redis 不可用时的降级回源入口 */
    ConfigItemVO selectConfigByKey(@Param("configKey") String configKey);
}
