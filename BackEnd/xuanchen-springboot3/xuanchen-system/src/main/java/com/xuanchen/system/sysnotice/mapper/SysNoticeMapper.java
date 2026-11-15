package com.xuanchen.system.sysnotice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.system.sysnotice.entity.SysNotice;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Mapper --> 通知
 *
 * @author XuanChen
 * @date 2025-10-21
 */
@Repository
public interface SysNoticeMapper extends BaseMapper<SysNotice> {
    /**
     * 分页列表(用户)
     *
     * @param page
     * @param sysNotice
     * @return
     */
    List<SysNotice> listUser(@Param("page") Page<SysNotice> page, @Param("sysNotice") SysNotice sysNotice);

    /**
     * 分页列表(管理)
     *
     * @param page
     * @param sysNotice
     * @return
     */
    List<SysNotice> listManage(@Param("page") Page<SysNotice> page, @Param("sysNotice") SysNotice sysNotice);

    /**
     * 定时发布：事务内按主键加行锁后读取状态与发布时间。
     * 只 select 需要的列并写成属性别名，不依赖驼峰映射配置；
     * FOR UPDATE 防止多实例 / 相邻两轮扫描重复生成接收人状态行。
     *
     * @param id 通知ID
     * @return 通知（不存在返回 null）
     */
    @Select("SELECT id, status, publish_type AS publishType, publish_time AS publishTime "
            + "FROM sys_notice WHERE id = #{id} FOR UPDATE")
    SysNotice selectForUpdate(@Param("id") String id);
}

