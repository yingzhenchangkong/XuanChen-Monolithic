package com.xuanchen.common.richcontent;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 服务端派生的三种阅读产物。
 * html 供 PC v-html / 兼容旧客户端；nodes 供 uni-app rich-text；
 * text 供列表摘要与检索。三者均由同一份权威 JSON（或清洗后的存量 HTML）生成，
 * 保证 PC 与 APP 排版一致。
 */
@Data
public class RichContentVO {
    /** 净化后的 HTML，全部样式内联，不含 class / 事件属性 */
    private String html;
    /** 纯文本摘要（最长 RichSchema.SUMMARY_LENGTH） */
    private String text;
    /** uni-app rich-text 节点数组，元素为 {name,attrs,children} 或 {type:'text',text} */
    private List<Map<String, Object>> nodes;
    /** 1 = legacy HTML；2 = tiptap-json */
    private Integer format;
}
