package com.xuanchen.common.richcontent;

import com.xuanchen.common.exception.BusinessException;

import java.util.List;
import java.util.Map;

/**
 * schema v1 JSON → 净化 HTML / 纯文本 / uni-app 节点数组。
 *
 * <p>这是 Java 侧唯一的渲染实现，PC 与 APP 的排版一致性由它保证：
 * 不依赖任何前端 CSS class，对齐与颜色全部输出为受控内联样式。</p>
 */
public final class RichContentRenderer {

    private RichContentRenderer() {
    }

    /** 从前端提交的 Tiptap JSON 派生三种产物 */
    public static RichContentVO fromJson(String json, RichContentOptions opts) {
        Map<String, Object> root;
        try {
            root = RichJson.parse(json);
        } catch (Exception e) {
            throw new BusinessException(400, "富文本内容不是合法 JSON");
        }
        RichSchema.validate(root);
        StringBuilder html = new StringBuilder();
        StringBuilder text = new StringBuilder();
        renderChildren(root, html, text, opts);
        RichContentVO vo = fromHtml(html.toString());
        vo.setText(RichHtmlUtil.toSummary(text.toString()));
        vo.setFormat(RichSchema.FORMAT_TIPTAP_JSON);
        return vo;
    }

    /** 从已经清洗过的 HTML 派生三种产物（存量数据与预览回显共用） */
    public static RichContentVO fromHtml(String cleanHtml) {
        String safe = cleanHtml == null ? "" : cleanHtml;
        RichContentVO vo = new RichContentVO();
        vo.setHtml(safe);
        vo.setText(RichHtmlUtil.toSummary(RichHtmlUtil.extractText(safe)));
        vo.setNodes(RichHtmlUtil.toNodes(safe));
        return vo;
    }

    private static void renderChildren(Map<String, Object> parent, StringBuilder html, StringBuilder text,
                                       RichContentOptions opts) {
        for (Map<String, Object> child : RichJson.children(parent)) {
            renderNode(child, html, text, opts);
        }
    }

    private static void renderNode(Map<String, Object> node, StringBuilder html, StringBuilder text,
                                   RichContentOptions opts) {
        String type = RichJson.text(node, "type");
        Map<String, Object> attrs = RichJson.attrs(node);
        switch (type) {
            case "doc" -> renderChildren(node, html, text, opts);
            case "paragraph" -> {
                html.append("<p").append(alignStyle(node)).append(">");
                if (RichJson.children(node).isEmpty()) {
                    html.append("<br>");
                } else {
                    renderChildren(node, html, text, opts);
                }
                html.append("</p>");
                text.append('\n');
            }
            case "heading" -> {
                // 1~6 与前端 StarterKit heading.levels 保持一致，避免 4/5/6 级标题被压成 h3
                int level = Math.min(6, Math.max(1, RichJson.intOf(attrs, "level", 1)));
                html.append("<h").append(level).append(alignStyle(node)).append(">");
                renderChildren(node, html, text, opts);
                html.append("</h").append(level).append(">");
                text.append('\n');
            }
            case "text" -> {
                String raw = RichJson.text(node, "text");
                html.append(applyMarks(RichHtmlUtil.escapeHtml(raw), RichJson.marks(node), opts));
                text.append(raw);
            }
            case "hardBreak" -> {
                html.append("<br>");
                text.append('\n');
            }
            case "image" -> {
                String src = RichUrlPolicy.normalizeSrc(RichJson.text(attrs, "src"), opts);
                if (src != null) {
                    html.append("<img src=\"").append(RichHtmlUtil.escapeHtml(src)).append("\"");
                    String alt = RichJson.text(attrs, "alt");
                    if (!alt.isBlank()) {
                        html.append(" alt=\"").append(RichHtmlUtil.escapeHtml(alt)).append("\"");
                    }
                    html.append(" style=\"max-width:100%;height:auto\" />");
                }
                text.append("[图片]");
            }
            case "bulletList" -> {
                html.append("<ul>");
                renderChildren(node, html, text, opts);
                html.append("</ul>");
            }
            case "orderedList" -> {
                html.append("<ol>");
                renderChildren(node, html, text, opts);
                html.append("</ol>");
            }
            case "listItem" -> {
                html.append("<li>");
                renderChildren(node, html, text, opts);
                html.append("</li>");
                text.append('\n');
            }
            case "blockquote" -> {
                html.append("<blockquote>");
                renderChildren(node, html, text, opts);
                html.append("</blockquote>");
            }
            case "codeBlock" -> {
                html.append("<pre><code>");
                for (Map<String, Object> child : RichJson.children(node)) {
                    String code = RichJson.text(child, "text");
                    html.append(RichHtmlUtil.escapeHtml(code));
                    text.append(code);
                }
                html.append("</code></pre>");
                text.append('\n');
            }
            case "horizontalRule" -> {
                html.append("<hr>");
                text.append('\n');
            }
            default -> throw new BusinessException(400, "不支持的内容节点：" + type);
        }
    }

    private static String alignStyle(Map<String, Object> node) {
        String align = RichJson.text(RichJson.attrs(node), "textAlign");
        return RichSchema.isAllowedAlignment(align) ? " style=\"text-align:" + align + "\"" : "";
    }

    /** marks 按数组顺序由内向外包裹；link 与 textStyle 的属性在此统一做白名单校验 */
    private static String applyMarks(String escaped, List<Map<String, Object>> marks, RichContentOptions opts) {
        String out = escaped;
        for (int i = marks.size() - 1; i >= 0; i--) {
            Map<String, Object> mark = marks.get(i);
            Map<String, Object> attrs = RichJson.attrs(mark);
            switch (RichJson.text(mark, "type")) {
                case "bold" -> out = "<strong>" + out + "</strong>";
                case "italic" -> out = "<em>" + out + "</em>";
                case "underline" -> out = "<u>" + out + "</u>";
                case "strike" -> out = "<s>" + out + "</s>";
                case "code" -> out = "<code>" + out + "</code>";
                case "textStyle" -> {
                    String color = RichJson.text(attrs, "color");
                    String backgroundColor = RichJson.text(attrs, "backgroundColor");
                    StringBuilder style = new StringBuilder();
                    if (RichSchema.isSafeColor(color)) {
                        style.append("color:").append(color).append(";");
                    }
                    if (RichSchema.isSafeColor(backgroundColor)) {
                        style.append("background-color:").append(backgroundColor).append(";");
                    }
                    if (style.length() > 0) {
                        out = "<span style=\"" + style + "\">" + out + "</span>";
                    }
                }
                case "link" -> {
                    String href = RichUrlPolicy.normalizeHref(RichJson.text(attrs, "href"), opts);
                    if (href != null) {
                        out = "<a href=\"" + RichHtmlUtil.escapeHtml(href)
                                + "\" target=\"_blank\" rel=\"noopener noreferrer\">" + out + "</a>";
                    }
                }
                default -> {
                    // schema 校验已拦截未知 mark
                }
            }
        }
        return out;
    }
}
