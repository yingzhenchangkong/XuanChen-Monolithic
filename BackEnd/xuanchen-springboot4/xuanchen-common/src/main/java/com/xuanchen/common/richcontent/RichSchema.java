package com.xuanchen.common.richcontent;

import com.xuanchen.common.exception.BusinessException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 统一富文本 schema v1：服务端唯一允许进入业务表的节点 / 标记白名单。
 *
 * <p>前端 Tiptap preset 必须与此保持一致；新增节点需要同步修改
 * RichContentRenderer 的 HTML 与 uni-app 节点映射，并升级 SCHEMA_VERSION。
 * 校验采取「严格拒绝危险值 + 未知属性忽略」策略：Tiptap 版本升级带来的
 * 新属性不会导致整篇内容被拒，但渲染器只读取此处列出的白名单属性。</p>
 */
public final class RichSchema {

    public static final int SCHEMA_VERSION = 1;

    /** 1 = 存量 Quill HTML（读时用白名单清洗）；2 = Tiptap JSON 权威副本 */
    public static final int FORMAT_LEGACY_HTML = 1;
    public static final int FORMAT_TIPTAP_JSON = 2;

    private static final int MAX_DEPTH = 24;
    private static final int MAX_NODES = 5000;
    private static final int MAX_TEXT_TOTAL = 200_000;
    public static final int MAX_JSON_LENGTH = 500_000;
    public static final int SUMMARY_LENGTH = 500;

    private static final Set<String> NODES = Set.of(
            "doc", "paragraph", "text", "hardBreak", "heading",
            "bulletList", "orderedList", "listItem", "blockquote",
            "codeBlock", "horizontalRule", "image");

    private static final Set<String> MARKS = Set.of(
            "bold", "italic", "underline", "strike", "code", "link", "textStyle");

    private static final Set<String> ALIGNMENTS = Set.of("left", "center", "right", "justify");
    /**
     * 颜色只接受 hex / 颜色名 / rgb()/rgba() 的严格数字形式：
     * 前端 BackgroundColor 扩展的 isValidCSSStyleValue 会放行 rgb()，双端口径需一致；
     * 正则不含引号、分号、括号外字符，杜绝借颜色值注入 style 属性。
     */
    private static final Pattern SAFE_COLOR = Pattern.compile(
            "^(#[0-9a-fA-F]{3,8}|[a-zA-Z]{1,20}|rgba?\\(\\s*\\d{1,3}\\s*,\\s*\\d{1,3}\\s*,\\s*\\d{1,3}\\s*(?:,\\s*(?:0|1|0?\\.\\d+)\\s*)?\\))$");

    private RichSchema() {
    }

    /** 校验整棵文档树，失败抛 400，调用方事务内可直接回滚 */
    public static void validate(Map<String, Object> root) {
        try {
            if (root == null || !"doc".equals(RichJson.text(root, "type"))) {
                throw invalid("富文本内容根节点必须是 doc");
            }
            walk(root, 0, new Counter());
        } catch (IllegalArgumentException e) {
            throw invalid("富文本内容格式不合法：" + e.getMessage());
        }
    }

    /** 空内容判定：只有空白文本且无图片视为空，避免 <p><br></p> 被当成有效通知 */
    public static boolean isEmpty(Map<String, Object> root) {
        return !hasVisibleContent(root);
    }

    private static boolean hasVisibleContent(Map<String, Object> node) {
        if (node == null) {
            return false;
        }
        String type = RichJson.text(node, "type");
        if ("image".equals(type)) {
            return true;
        }
        if ("text".equals(type) && !RichJson.text(node, "text").trim().isEmpty()) {
            return true;
        }
        for (Map<String, Object> child : RichJson.children(node)) {
            if (hasVisibleContent(child)) {
                return true;
            }
        }
        return false;
    }

    private static void walk(Map<String, Object> node, int depth, Counter counter) {
        if (depth > MAX_DEPTH || ++counter.nodes > MAX_NODES) {
            throw invalid("富文本内容层级过深或节点过多");
        }
        String type = RichJson.text(node, "type");
        if (!NODES.contains(type)) {
            throw invalid("不支持的内容节点：" + type);
        }
        if (node.containsKey("attrs") && !(node.get("attrs") instanceof Map<?, ?>)) {
            throw invalid("节点属性格式不合法");
        }
        Map<String, Object> attrs = RichJson.attrs(node);
        validateNodeAttrs(type, attrs);

        List<Map<String, Object>> marks = RichJson.marks(node);
        for (Map<String, Object> mark : marks) {
            String markType = RichJson.text(mark, "type");
            if (!MARKS.contains(markType)) {
                throw invalid("不支持的文本格式：" + markType);
            }
            validateMarkAttrs(markType, RichJson.attrs(mark));
        }

        if ("text".equals(type)) {
            counter.textLength += RichJson.text(node, "text").length();
            if (counter.textLength > MAX_TEXT_TOTAL) {
                throw invalid("富文本内容超出长度限制");
            }
        }
        for (Map<String, Object> child : RichJson.children(node)) {
            walk(child, depth + 1, counter);
        }
    }

    private static void validateNodeAttrs(String type, Map<String, Object> attrs) {
        if ("image".equals(type)) {
            String src = RichJson.text(attrs, "src");
            if (src.isBlank()) {
                throw invalid("图片地址不能为空");
            }
            if (isUnsafeProtocol(src)) {
                throw invalid("图片地址协议不合法");
            }
        }
        if (("paragraph".equals(type) || "heading".equals(type)) && attrs.containsKey("textAlign")) {
            String align = RichJson.text(attrs, "textAlign");
            if (!align.isEmpty() && !ALIGNMENTS.contains(align)) {
                throw invalid("不支持的对齐方式：" + align);
            }
        }
    }

    private static void validateMarkAttrs(String markType, Map<String, Object> attrs) {
        if ("link".equals(markType)) {
            String href = RichJson.text(attrs, "href");
            if (href.isBlank() || isUnsafeProtocol(href)) {
                throw invalid("链接地址不合法");
            }
        }
        if ("textStyle".equals(markType) && attrs.containsKey("color")) {
            String color = RichJson.text(attrs, "color");
            if (!color.isEmpty() && !SAFE_COLOR.matcher(color).matches()) {
                throw invalid("文字颜色不合法");
            }
        }
        // 文字背景色与文字颜色共用 textStyle mark，需单独校验防止借该属性注入样式
        if ("textStyle".equals(markType) && attrs.containsKey("backgroundColor")) {
            String backgroundColor = RichJson.text(attrs, "backgroundColor");
            if (!backgroundColor.isEmpty() && !SAFE_COLOR.matcher(backgroundColor).matches()) {
                throw invalid("文字背景颜色不合法");
            }
        }
    }

    /** 拒绝 javascript: / data: / vbscript: 及任何含控制字符的伪协议 */
    public static boolean isUnsafeProtocol(String value) {
        String v = value.trim().toLowerCase();
        if (v.startsWith("javascript:") || v.startsWith("data:") || v.startsWith("vbscript:")
                || v.startsWith("file:")) {
            return true;
        }
        return v.matches("^[a-z]*[\\s\\x00-\\x1f]+[a-z]*script:.*$");
    }

    public static boolean isAllowedAlignment(String align) {
        return ALIGNMENTS.contains(align);
    }

    public static boolean isSafeColor(String color) {
        return color != null && SAFE_COLOR.matcher(color).matches();
    }

    private static BusinessException invalid(String msg) {
        return new BusinessException(400, msg);
    }

    private static final class Counter {
        private int nodes;
        private int textLength;
    }
}
