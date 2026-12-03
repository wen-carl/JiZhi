package com.jizhi.core.data.db

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `列表往返后保持不变`() {
        val list = listOf("帘外五更风，消受晓寒时节。", "刚剩秋辇一半，拥透帘残月。")
        val encoded = converters.fromStringList(list)
        assertEquals(list, converters.toStringList(encoded))
    }

    @Test
    fun `空列表往返`() {
        val encoded = converters.fromStringList(emptyList())
        assertEquals(emptyList<String>(), converters.toStringList(encoded))
    }

    @Test
    fun `null 视为空列表`() {
        assertEquals(emptyList<String>(), converters.toStringList(converters.fromStringList(null)))
    }

    @Test
    fun `空字符串解码为空列表`() {
        assertEquals(emptyList<String>(), converters.toStringList(""))
    }

    @Test
    fun `编码结果是合法 JSON`() {
        val encoded = converters.fromStringList(listOf("甲", "乙"))
        assertEquals("""["甲","乙"]""", encoded)
    }
}
