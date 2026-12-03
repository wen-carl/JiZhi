package com.jizhi.core.model

/**
 * WCAG 对比度计算
 *
 * Material 的 `Contrast` 只接受 Y 值（相对亮度）而非 ARGB，
 * 因此这里自己按 WCAG 2.1 实现 —— 纯函数，可单测。
 */
object Contrast {

    /** 正文可读性阈值（WCAG AA） */
    const val RATIO_AA = 4.5

    /** 大字号与图形元素的阈值（WCAG AA Large） */
    const val RATIO_AA_LARGE = 3.0

    /**
     * 相对亮度（WCAG 定义，0 ~ 1）
     */
    fun luminance(argb: Int): Double {
        val r = linearize(channel(argb, 16))
        val g = linearize(channel(argb, 8))
        val b = linearize(channel(argb, 0))
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /**
     * 两个颜色的对比度（1 ~ 21）
     */
    fun ratio(argb1: Int, argb2: Int): Double {
        val y1 = luminance(argb1)
        val y2 = luminance(argb2)
        val lighter = maxOf(y1, y2)
        val darker = minOf(y1, y2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * 是否达到正文可读标准
     */
    fun isReadable(foreground: Int, background: Int): Boolean =
        ratio(foreground, background) >= RATIO_AA

    /** 取指定位通道的 0~1 值 */
    private fun channel(argb: Int, shift: Int): Double =
        ((argb shr shift) and 0xFF) / 255.0

    /** sRGB 反伽马校正 */
    private fun linearize(value: Double): Double =
        if (value <= 0.03928) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
}
