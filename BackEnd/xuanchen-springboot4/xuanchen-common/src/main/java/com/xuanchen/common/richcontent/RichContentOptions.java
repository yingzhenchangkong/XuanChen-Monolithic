package com.xuanchen.common.richcontent;

import java.util.Set;

/** 富文本渲染环境：图片 / 链接绝对化与域名白名单，由 xuanchen.rich.* 配置注入 */
public record RichContentOptions(String publicBaseUrl, Set<String> allowHosts, String staticPrefix) {

    public RichContentOptions {
        publicBaseUrl = publicBaseUrl == null ? "" : publicBaseUrl.trim().replaceAll("/+$", "");
        allowHosts = allowHosts == null ? Set.of() : Set.copyOf(allowHosts);
        if (staticPrefix == null || staticPrefix.isBlank()) {
            staticPrefix = "/filemanage/static/";
        }
        if (!staticPrefix.startsWith("/")) {
            staticPrefix = "/" + staticPrefix;
        }
        if (!staticPrefix.endsWith("/")) {
            staticPrefix = staticPrefix + "/";
        }
    }
}
