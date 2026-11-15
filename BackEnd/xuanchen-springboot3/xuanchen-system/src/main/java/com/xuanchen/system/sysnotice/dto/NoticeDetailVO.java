package com.xuanchen.system.sysnotice.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 通知详情：正文三种产物全部由服务端派生，列表接口不再回传 HTML 全文。
 * html 供 PC v-html / 旧客户端兼容，nodes 供 uni-app rich-text，text 供摘要与检索。
 */
@Data
public class NoticeDetailVO {
    private String id;
    private String title;
    private String createBy;
    private String createName;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    /** 净化后的 HTML（样式全部内联） */
    private String html;
    /** 纯文本摘要 */
    private String text;
    /** uni-app rich-text 节点数组 */
    private List<Map<String, Object>> nodes;
    /** 1=存量 Quill HTML；2=Tiptap JSON */
    private Integer format;
    /** 状态：0=待发布 1=已发布 2=已撤销 3=已取消定时 */
    private Integer status;
    private String statusName;
    /** 发布方式：1=立即发布 2=定时发布 */
    private Integer publishType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime publishTime;
    /** 接收范围显示名汇总，如「研发部、管理员、张三」 */
    private String targetSummary;
}
