package com.cimdy.ui.widget.component.util;

/**
 * 数值工具：抽取自各组件里反复出现的「本地 clamp」实现，作为共享原语。
 *
 */
public final class MathUtil {

    private MathUtil() {}

    /** 将 {@code v} 钳制到 {@code [lo, hi]}；{@code v} 为 NaN 时返回 {@code lo}。 */
    public static double clamp(double v, double lo, double hi) {
        return Double.isNaN(v) ? lo : Math.max(lo, Math.min(hi, v));
    }
}
