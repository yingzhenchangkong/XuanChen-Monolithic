package com.xuanchen.common.richcontent;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 存量 Quill HTML（format=1）读时清洗：白名单标签 + 白名单样式 + URL 归一化。
 * Quill 用 ql-align-* / ql-indent-* / ql-size-* 表达格式，APP 端不套外部 CSS，
 * 这里把它们转换成受控内联样式，让旧通知在手机端也能保留对齐与缩进。
 */
public final class LegacyHtmlCleaner {

    private static final String[] TAGS = {
            "p", "br", "strong", "b", "em", "i", "u", "s", "strike",
            "h1", "h2", "h3", "h4", "h5", "h6", "ul", "ol", "li",
            "blockquote", "pre", "code", "hr", "a", "img", "span", "div"
    };

    private static final Set<String> KEEP_ATTRS = Set.of(
            "href", "src", "alt", "title", "target", "rel", "style", "start");

    private static final Pattern SAFE_DECL = Pattern.compile(
            "^(text-align|color|background-color|font-size|font-weight|text-decoration|margin-left|max-width|height)"
                    + "\\s*:\\s*[a-zA-Z0-9#%.,\\- ]+$");

    private LegacyHtmlCleaner() {
    }

    public static String clean(String raw, RichContentOptions opts) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        Document doc = Jsoup.parseBodyFragment(raw);
        for (Element el : doc.getAllElements()) {
            rewrite(el, opts);
        }
        return Jsoup.clean(doc.body().html(), safelist());
    }

    private static void rewrite(Element el, RichContentOptions opts) {
        List<String> styles = new ArrayList<>();
        for (String cls : new ArrayList<>(el.classNames())) {
            if (cls.startsWith("ql-align-")) {
                String align = cls.substring("ql-align-".length());
                if (RichSchema.isAllowedAlignment(align)) {
                    styles.add("text-align:" + align);
                }
            } else if (cls.startsWith("ql-indent-")) {
                try {
                    int level = Integer.parseInt(cls.substring("ql-indent-".length()));
                    if (level > 0 && level <= 8) {
                        styles.add("margin-left:" + (level * 24) + "px");
                    }
                } catch (NumberFormatException ignored) {
                    // 非法缩进级别直接忽略
                }
            } else if (cls.startsWith("ql-size-")) {
                switch (cls.substring("ql-size-".length())) {
                    case "small" -> styles.add("font-size:12px");
                    case "large" -> styles.add("font-size:18px");
                    case "huge" -> styles.add("font-size:24px");
                    default -> {
                    }
                }
            }
        }

        String inline = el.attr("style");
        for (String decl : inline.split(";")) {
            String item = decl.trim();
            if (SAFE_DECL.matcher(item).matches() && !item.toLowerCase().contains("url(")) {
                styles.add(item);
            }
        }

        for (Attribute attr : new ArrayList<>(el.attributes().asList())) {
            String key = attr.getKey();
            if (key.startsWith("on") || !KEEP_ATTRS.contains(key)) {
                el.removeAttr(key);
            }
        }

        if (el.hasAttr("href")) {
            String href = RichUrlPolicy.normalizeHref(el.attr("href"), opts);
            if (href == null) {
                el.removeAttr("href");
            } else {
                el.attr("href", href);
                el.attr("target", "_blank");
                el.attr("rel", "noopener noreferrer");
            }
        }
        if (el.hasAttr("src")) {
            String src = RichUrlPolicy.normalizeSrc(el.attr("src"), opts);
            if (src == null) {
                el.removeAttr("src");
            } else {
                el.attr("src", src);
            }
        }
        if (!styles.isEmpty()) {
            el.attr("style", String.join(";", styles));
        }
    }

    private static Safelist safelist() {
        Safelist list = Safelist.none();
        for (String tag : TAGS) {
            list.addTags(tag);
            list.addAttributes(tag, "style", "href", "src", "alt", "title", "target", "rel", "start");
        }
        list.addProtocols("a", "href", "http", "https", "mailto");
        list.addProtocols("img", "src", "http", "https");
        return list;
    }
}
