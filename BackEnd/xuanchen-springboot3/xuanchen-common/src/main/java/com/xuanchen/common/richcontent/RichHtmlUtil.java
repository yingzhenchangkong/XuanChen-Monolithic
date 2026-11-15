package com.xuanchen.common.richcontent;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** HTML 转义、纯文本提取、uni-app rich-text 节点数组生成的共用工具 */
public final class RichHtmlUtil {

    private static final int MAX_NODE_DEPTH = 30;

    private RichHtmlUtil() {
    }

    public static String escapeHtml(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(raw.length() + 16);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    /** 从已净化 HTML 生成 uni-app rich-text 节点数组（不使用 class，样式全部内联） */
    public static List<Map<String, Object>> toNodes(String cleanHtml) {
        Document doc = Jsoup.parseBodyFragment(cleanHtml == null ? "" : cleanHtml);
        return childrenOf(doc.body(), 0);
    }

    private static List<Map<String, Object>> childrenOf(Element parent, int depth) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (depth > MAX_NODE_DEPTH) {
            return result;
        }
        for (Node child : parent.childNodes()) {
            if (child instanceof TextNode textNode) {
                String text = textNode.getWholeText();
                if (!text.isEmpty()) {
                    Map<String, Object> node = new LinkedHashMap<>();
                    node.put("type", "text");
                    node.put("text", text);
                    result.add(node);
                }
            } else if (child instanceof Element el) {
                Map<String, Object> node = new LinkedHashMap<>();
                node.put("name", el.tagName());
                Map<String, String> attrs = new LinkedHashMap<>();
                putAttr(attrs, el, "style");
                putAttr(attrs, el, "src");
                putAttr(attrs, el, "alt");
                putAttr(attrs, el, "href");
                putAttr(attrs, el, "target");
                putAttr(attrs, el, "rel");
                if (!attrs.isEmpty()) {
                    node.put("attrs", attrs);
                }
                if (!el.childNodes().isEmpty()) {
                    node.put("children", childrenOf(el, depth + 1));
                }
                result.add(node);
            }
        }
        return result;
    }

    private static void putAttr(Map<String, String> attrs, Element el, String key) {
        String value = el.attr(key);
        if (!value.isEmpty()) {
            attrs.put(key, value);
        }
    }

    /** 纯文本：块级节点补换行，图片占位，供摘要与检索使用 */
    public static String extractText(String cleanHtml) {
        Document doc = Jsoup.parseBodyFragment(cleanHtml == null ? "" : cleanHtml);
        StringBuilder out = new StringBuilder();
        appendText(doc.body(), out);
        return out.toString();
    }

    private static void appendText(Node node, StringBuilder out) {
        if (node instanceof TextNode textNode) {
            out.append(textNode.getWholeText());
            return;
        }
        if (!(node instanceof Element el)) {
            return;
        }
        String tag = el.tagName();
        if ("br".equals(tag)) {
            out.append('\n');
        }
        if ("img".equals(tag)) {
            out.append("[图片]");
        }
        for (Node child : el.childNodes()) {
            appendText(child, out);
        }
        if (isBlock(tag)) {
            out.append('\n');
        }
    }

    private static boolean isBlock(String tag) {
        return switch (tag) {
            case "p", "div", "li", "ul", "ol", "blockquote", "pre", "hr", "h1", "h2", "h3",
                 "h4", "h5", "h6", "table", "tr" -> true;
            default -> false;
        };
    }

    public static String toSummary(String text) {
        String value = text == null ? "" : text.replace('\u00a0', ' ');
        value = value.replaceAll("[ \\t]+", " ").replaceAll("\\n{2,}", "\n").trim();
        if (value.length() > RichSchema.SUMMARY_LENGTH) {
            value = value.substring(0, RichSchema.SUMMARY_LENGTH);
        }
        return value;
    }
}
