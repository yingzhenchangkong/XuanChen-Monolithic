package com.xuanchen.businessprocess.gantt.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.businessprocess.gantt.entity.GanttTask;
import com.xuanchen.businessprocess.gantt.vo.GanttTaskVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Mapper 接口-->甘特任务
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Repository
public interface GanttTaskMapper extends BaseMapper<GanttTask> {

    /** 按项目一次性取全部任务（自定义 SQL 见同包 xml/GanttTaskMapper.xml） */
    List<GanttTaskVO> selectPlanTasks(@Param("projectId") String projectId);
}
