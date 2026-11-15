package com.xuanchen.system.sysnotice.dto;

import lombok.Data;

/** 发布前预览入参：只提交 Tiptap JSON，服务端只渲染不落库 */
@Data
public class NoticePreviewDTO {
    /** 权威副本：Tiptap editor.getJSON() 序列化结果 */
    private String contentJson;
}
