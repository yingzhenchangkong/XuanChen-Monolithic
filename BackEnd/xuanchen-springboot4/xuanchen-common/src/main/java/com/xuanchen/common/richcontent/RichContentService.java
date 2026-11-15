package com.xuanchen.common.richcontent;

import com.xuanchen.common.exception.BusinessException;
import com.xuanchen.common.utils.JsonUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 平台层统一富文本服务：业务只提交 Tiptap JSON，其余产物全部由服务端派生。
 * 第二个业务接入时只需注入本服务 + 业务表加 4 列，无需改动内核。
 */
@Component
public class RichContentService {

    @Value("${xuanchen.rich.public-base-url:}")
    private String publicBaseUrl;

    @Value("${xuanchen.rich.allow-hosts:}")
    private String allowHosts;

    @Value("${xuanchen.rich.static-prefix:/filemanage/static/}")
    private String staticPrefix;

    /** 校验 + 派生：发布、预览共用，返回净化 HTML / 摘要 / APP 节点 */
    public RichContentVO derive(String contentJson) {
        if (contentJson == null || contentJson.isBlank()) {
            throw new BusinessException(400, "通知内容不能为空！");
        }
        if (contentJson.length() > RichSchema.MAX_JSON_LENGTH) {
            throw new BusinessException(400, "通知内容超出长度限制！");
        }
        Map<String, Object> root;
        try {
            root = RichJson.parse(contentJson);
        } catch (Exception e) {
            throw new BusinessException(400, "通知内容不是合法 JSON！");
        }
        RichSchema.validate(root);
        if (RichSchema.isEmpty(root)) {
            throw new BusinessException(400, "通知内容不能为空！");
        }
        try {
            return RichContentRenderer.fromJson(contentJson, options());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(400, "通知内容解析失败！");
        }
    }

    /** 存量 format=1 的 Quill HTML：白名单清洗后派生同样三种产物，不做批量迁移 */
    public RichContentVO legacy(String html) {
        RichContentVO vo = RichContentRenderer.fromHtml(LegacyHtmlCleaner.clean(html, options()));
        vo.setFormat(RichSchema.FORMAT_LEGACY_HTML);
        return vo;
    }

    /** 规范化 JSON 后入库（去空白），避免存前端原样大串 */
    public String normalizeJson(String contentJson) {
        return JsonUtils.toJson(RichJson.parse(contentJson));
    }

    private RichContentOptions options() {
        Set<String> hosts = new LinkedHashSet<>();
        if (allowHosts != null && !allowHosts.isBlank()) {
            Arrays.stream(allowHosts.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(hosts::add);
        }
        return new RichContentOptions(publicBaseUrl, hosts, staticPrefix);
    }
}
