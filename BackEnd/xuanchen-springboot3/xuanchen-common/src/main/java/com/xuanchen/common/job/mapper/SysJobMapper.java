package com.xuanchen.common.job.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.common.job.entity.SysJob;
import org.apache.ibatis.annotations.Mapper;

/**
 * sys_job 持久层。
 *
 * @author XuanChen
 * @date 2026-11-15
 */
@Mapper
public interface SysJobMapper extends BaseMapper<SysJob> {
}
