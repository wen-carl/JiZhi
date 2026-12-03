package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {

    @Test
    fun `黑底白字的对比度为 21`() {
        assertEquals(21.0, Contrast.ratio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
    }

    @Test
    fun `同色对比度为 1`() {
        assertEquals(1.0, Contrast.ratio(0xFF123456.toInt(), 0xFF123456.toInt()), 0.001)
    }

    @Test
    fun `相对亮度在 0 到 1 之间`() {
        assertEquals(0.0, Contrast.luminance(0xFF000000.toInt()), 0.001)
        assertEquals(1.0, Contrast.luminance(0xFFFFFFFF.toInt()), 0.001)
    }

    @Test
    fun `对比度是对称的`() {
        val a = 0xFF1E5AA8.toInt()
        val b = 0xFFF2F5F7.toInt()
        assertEquals(Contrast.ratio(a, b), Contrast.ratio(b, a), 0.0001)
    }

    @Test
    fun `青花瓷主色与纸白可读`() {
        // 实测：primary 235EAC / surface F7FAFC 对比度 6.13
        assertTrue(Contrast.isReadable(0xFF235EAC.toInt(), 0xFFF7FAFC.toInt()))
    }

    @Test
    fun `可读性判定遵循 AA 阈值`() {
        val fg = 0xFF235EAC.toInt()
        val bg = 0xFFF7FAFC.toInt()
        assertTrue(Contrast.ratio(fg, bg) >= Contrast.RATIO_AA)
    }
}
