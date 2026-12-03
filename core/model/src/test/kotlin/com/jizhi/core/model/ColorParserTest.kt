package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColorParserTest {

    @Test
    fun `解析八位 ARGB`() {
        assertEquals(0x80000000.toInt(), ColorParser.parse("#80000000"))
        assertEquals(0xFFFFFFFF.toInt(), ColorParser.parse("#FFFFFFFF"))
    }

    @Test
    fun `解析六位 RGB 时 alpha 视为不透明`() {
        assertEquals(0xFF123456.toInt(), ColorParser.parse("#123456"))
    }

    @Test
    fun `可省略井号`() {
        assertEquals(0x80000000.toInt(), ColorParser.parse("80000000"))
    }

    @Test
    fun `忽略前后空白与大小写`() {
        assertEquals(0xFFAABBCC.toInt(), ColorParser.parse("  #aabbcc  "))
    }

    @Test
    fun `非法输入返回 null`() {
        assertNull(ColorParser.parse(""))
        assertNull(ColorParser.parse("#"))
        assertNull(ColorParser.parse("#12345"))
        assertNull(ColorParser.parse("#1234567"))
        assertNull(ColorParser.parse("#GGGGGG"))
        assertNull(ColorParser.parse("红色"))
    }

    @Test
    fun `格式化为八位大写十六进制`() {
        assertEquals("#80000000", ColorParser.format(0x80000000.toInt()))
        assertEquals("#FFFFFFFF", ColorParser.format(0xFFFFFFFF.toInt()))
    }

    @Test
    fun `解析后格式化可往返`() {
        val color = 0xCC334455.toInt()
        assertEquals(color, ColorParser.parse(ColorParser.format(color)))
    }
}
