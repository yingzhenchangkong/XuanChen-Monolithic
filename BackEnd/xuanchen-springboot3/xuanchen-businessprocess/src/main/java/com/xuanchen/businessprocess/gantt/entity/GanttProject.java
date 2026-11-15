package com.xuanchen.businessprocess.gantt.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.apache.fesod.sheet.annotation.write.style.ColumnWidth;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->甘特项目
 *
 * <p>日期统一用 yyyy-MM-dd 字符串，避免 sb3(Jackson2) / sb4(Jackson3) 的
 * 日期序列化差异；审计字段由 MybatisInterceptor 在 INSERT 时自动填充，业务代码不赋值。</p>
 *
 * @author XuanChen
 * @date 2026-11-13
 */
@Data
@TableName("gantt_project")
public class GanttProject implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @ExcelIgnore
    private String id;

    @ExcelProperty("项目编号")
    @ColumnWidth(20)
    private String projectCode;

    @ExcelProperty("项目名称")
    @ColumnWidth(30)
    private String projectName;

    @ExcelProperty("负责人")
    @ColumnWidth(18)
    private String ownerUserName;

    @ExcelProperty("开始日期")
    @ColumnWidth(16)
    private String startDate;

    @ExcelProperty("结束日期")
    @ColumnWidth(16)
    private String endDate;

    @ExcelProperty("项目说明")
    @ColumnWidth(40)
    private String description;

    /** 状态（1进行中 2已完成 3已归档） */
    @ExcelIgnore
    private Integer status;

    /** 删除状态（0正常 1已删除） */
    @ExcelIgnore
    @TableLogic
    private Integer delFlag;

    @ExcelIgnore
    private String createBy;

    @ExcelIgnore
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @ExcelIgnore
    private String updateBy;

    @ExcelIgnore
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
