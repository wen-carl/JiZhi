package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorPaletteTest {

    @Test
    fun `HSL 纯红转换正确`() {
        assertEquals(0xFFFF0000.toInt(), ColorPalette.hslToArgb(0.0, 1f, 0.5f))
    }

    @Test
    fun `HSL 纯绿转换正确`() {
        assertEquals(0xFF00FF00.toInt(), ColorPalette.hslToArgb(120.0, 1f, 0.5f))
    }

    @Test
    fun `HSL 纯蓝转换正确`() {
        assertEquals(0xFF0000FF.toInt(), ColorPalette.hslToArgb(240.0, 1f, 0.5f))
    }

    @Test
    fun `HSL 白色转换正确`() {
        assertEquals(0xFFFFFFFF.toInt(), ColorPalette.hslToArgb(0.0, 0f, 1f))
    }

    @Test
    fun `HSL 黑色转换正确`() {
        assertEquals(0xFF000000.toInt(), ColorPalette.hslToArgb(0.0, 0f, 0f))
    }

    @Test
    fun `ARGB 转 HSL 再转回得到原色`() {
        val original = 0xFF1E5AA8.toInt()
        val (h, s, l) = ColorPalette.argbToHsl(original)
        val roundTrip = ColorPalette.hslToArgb(h, s, l)
        // 允许 ±1 的通道误差
        for (shift in listOf(0, 8, 16)) {
            val a = (original shr shift) and 0xFF
            val b = (roundTrip shr shift) and 0xFF
            assertTrue("通道 $shift 误差过大: $a vs $b", kotlin.math.abs(a - b) <= 1)
        }
    }

    @Test
    fun `色盘不含重复颜色`() {
        assertEquals(ColorPalette.all.size, ColorPalette.all.toSet().size)
    }

    @Test
    fun `色盘颜色全部不透明`() {
        ColorPalette.all.forEach {
            assertEquals(0xFF, (it shr 24) and 0xFF)
        }
    }

    @Test
    fun `基础色板有 48 个颜色`() {
        assertEquals(48, ColorPalette.materialColors.size)
    }

    @Test
    fun `传统色名称不重复`() {
        val names = ColorPalette.traditionalColors.map { it.first }
        assertEquals(names.size, names.toSet().size)
    }
}
