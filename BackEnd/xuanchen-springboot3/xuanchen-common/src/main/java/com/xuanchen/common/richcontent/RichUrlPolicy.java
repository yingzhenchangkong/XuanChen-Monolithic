package com.xuanchen.common.richcontent;

import java.net.URI;
import java.util.Set;

/** 链接 / 图片地址白名单与绝对化：防止 javascript:、外链图片、APP 打不开的相对路径 */
public final class RichUrlPolicy {

    private RichUrlPolicy() {
    }

    /** 链接：只允许 http/https/mailto；配置 allowHosts 后额外校验域名 */
    public static String normalizeHref(String raw, RichContentOptions opts) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty() || RichSchema.isUnsafeProtocol(value)) {
            return null;
        }
        String lower = value.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("mailto:")) {
            return lower.startsWith("mailto:") ? value : (hostAllowed(value, opts) ? value : null);
        }
        if (value.startsWith("//")) {
            String absolute = "https:" + value;
            return hostAllowed(absolute, opts) ? absolute : null;
        }
        if (value.startsWith("/")) {
            return joinBase(opts.publicBaseUrl(), value);
        }
        return null;
    }

    /**
     * 图片：只允许文件中心路径（前端上传产出 /api/filemanage/static/...）。
     * 去掉前端代理前缀 /api 后拼上服务端公网基址，APP 端因此拿到绝对 URL。
     */
    public static String normalizeSrc(String raw, RichContentOptions opts) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty() || RichSchema.isUnsafeProtocol(value)) {
            return null;
        }
        String lower = value.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            if (!value.startsWith(opts.staticPrefix()) && !value.contains(opts.staticPrefix())) {
                // 允许配置白名单内的外链，否则一律拒绝
                return hostAllowed(value, opts) && !opts.allowHosts().isEmpty() ? value : null;
            }
            return hostAllowed(value, opts) ? value : null;
        }
        if (value.startsWith("//")) {
            String absolute = "https:" + value;
            return absolute.contains(opts.staticPrefix()) && hostAllowed(absolute, opts) ? absolute : null;
        }
        String path;
        if (value.startsWith("/")) {
            path = value.startsWith("/api/") ? value.substring(4) : value;
        } else if (!value.contains(":")) {
            path = opts.staticPrefix() + value.replaceFirst("^/+", "");
        } else {
            return null;
        }
        if (!path.startsWith(opts.staticPrefix())) {
            return null;
        }
        return joinBase(opts.publicBaseUrl(), path);
    }

    private static String joinBase(String base, String path) {
        if (base.isEmpty()) {
            return path;
        }
        return base + (path.startsWith("/") ? path : "/" + path);
    }

    private static boolean hostAllowed(String url, RichContentOptions opts) {
        Set<String> allowed = opts.allowHosts();
        if (allowed.isEmpty()) {
            return true;
        }
        try {
            String host = URI.create(url).getHost();
            if (host == null) {
                return false;
            }
            String lower = host.toLowerCase();
            for (String item : allowed) {
                String h = item.trim().toLowerCase();
                if (!h.isEmpty() && (lower.equals(h) || lower.endsWith("." + h))) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
