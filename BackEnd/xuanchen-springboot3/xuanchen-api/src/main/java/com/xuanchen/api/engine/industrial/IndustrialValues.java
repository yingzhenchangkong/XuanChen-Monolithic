package com.xuanchen.api.engine.industrial;

import com.xuanchen.api.entity.ApiPoint;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 工具-->工业采集-数值定标：原始值 × scale + offset
 *
 * @author XuanChen
 * @date 2026-11-14
 */
public final class IndustrialValues {

    private IndustrialValues() {
    }

    /**
     * 应用线性定标：数值型原始值 ×scale +offset（scale/offset 缺省 1/0）；
     * bool/string 原样返回；结果统一 BigDecimal（保留 4 位小数）便于 JSON 输出
     */
    public static Object scaled(ApiPoint p, Object raw) {
        if (raw == null) {
            return null;
        }
        BigDecimal scale = p.getScale() == null ? BigDecimal.ONE : p.getScale();
        BigDecimal offset = p.getOffset() == null ? BigDecimal.ZERO : p.getOffset();
        BigDecimal v;
        if (raw instanceof BigDecimal bd) {
            v = bd;
        } else if (raw instanceof Number n) {
            v = new BigDecimal(n.toString());
        } else {
            return raw;
        }
        return v.multiply(scale).add(offset).setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * 死区判定：与上次值偏差≤dead_zone 时沿用上次值（抑制无意义抖动上报）。
     * lastValues 由调用方持有（任务内 pointId → 上次工程值）。
     *
     * @return 实际输出值（可能为沿用值）
     */
    public static Object deadZone(ApiPoint p, Object value, java.util.Map<String, Object> lastValues) {
        if (p.getDeadZone() == null || value == null) {
            if (value != null) {
                lastValues.put(p.getId(), value);
            }
            return value;
        }
        Object last = lastValues.get(p.getId());
        if (last instanceof BigDecimal lb && value instanceof BigDecimal vb) {
            if (lb.subtract(vb).abs().compareTo(p.getDeadZone()) <= 0) {
                return lb;
            }
        }
        lastValues.put(p.getId(), value);
        return value;
    }
}
