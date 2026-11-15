package com.xuanchen.common.richcontent;

import com.xuanchen.common.utils.JsonUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON 访问适配层：只使用 java.util 容器，屏蔽 sb3 的 Jackson 2 与 sb4 的 Jackson 3
 * 在 JsonNode API 上的差异，使整个 richcontent 包在双端保持逐字节一致。
 */
public final class RichJson {

    private RichJson() {
    }

    public static Map<String, Object> parse(String json) {
        return JsonUtils.parseToMap(json);
    }

    public static String text(Map<String, Object> node, String key) {
        if (node == null) {
            return "";
        }
        Object value = node.get(key);
        if (value == null) {
            return "";
        }
        return value instanceof String s ? s : String.valueOf(value);
    }

    public static int intOf(Map<String, Object> node, String key, int fallback) {
        try {
            return Integer.parseInt(text(node, key).trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    public static Map<String, Object> attrs(Map<String, Object> node) {
        if (node == null) {
            return Map.of();
        }
        Object value = node.get("attrs");
        return value instanceof Map<?, ?> m ? cast(m) : Map.of();
    }

    public static List<Map<String, Object>> children(Map<String, Object> node) {
        return list(node == null ? null : node.get("content"));
    }

    public static List<Map<String, Object>> marks(Map<String, Object> node) {
        return list(node == null ? null : node.get("marks"));
    }

    public static List<Map<String, Object>> list(Object raw) {
        if (raw == null) {
            return List.of();
        }
        if (!(raw instanceof List<?> items)) {
            throw new IllegalArgumentException("字段应为数组");
        }
        List<Map<String, Object>> out = new ArrayList<>(items.size());
        for (Object item : items) {
            if (!(item instanceof Map<?, ?> m)) {
                throw new IllegalArgumentException("数组元素应为对象");
            }
            out.add(cast(m));
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> cast(Map<?, ?> raw) {
        return new LinkedHashMap<>((Map<String, Object>) raw);
    }
}
