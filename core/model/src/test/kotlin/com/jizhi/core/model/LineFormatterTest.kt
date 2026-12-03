package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineFormatterTest {

    @Test
    fun `默认模式原样返回`() {
        val content = "帘外五更风，消受晓寒时节。"
        assertEquals(content, LineFormatter.format(content, LineBreakMode.DEFAULT))
    }

    @Test
    fun `强制换行在逗号与句号后断行`() {
        val content = "帘外五更风，消受晓寒时节。刚剩秋辇一半。"
        val formatted = LineFormatter.format(content, LineBreakMode.FORCE_PUNCTUATION)
        assertEquals("帘外五更风，\n消受晓寒时节。\n刚剩秋辇一半。", formatted)
    }

    @Test
    fun `强制换行不在末字后断行`() {
        val formatted = LineFormatter.format("帘外五更风，消受晓寒时节。", LineBreakMode.FORCE_PUNCTUATION)
        assertTrue(!formatted.endsWith("\n"))
    }

    @Test
    fun `智能换行在行满时才断行`() {
        val content = "常记溪亭日暮，沉醉不知归路。兴尽晚回舟，误入藕花深处。"
        val formatted = LineFormatter.format(content, LineBreakMode.AUTO_PUNCTUATION, charsPerLine = 15)
        assertEquals("常记溪亭日暮，沉醉不知归路。兴尽晚回舟，\n误入藕花深处。", formatted)
    }

    @Test
    fun `智能换行对短内容不做处理`() {
        val content = "帘外五更风，消受晓寒时节。"
        assertEquals(content, LineFormatter.format(content, LineBreakMode.AUTO_PUNCTUATION, charsPerLine = 15))
    }

    @Test
    fun `split 丢弃空行`() {
        assertEquals(listOf("甲", "乙"), LineFormatter.split("甲\n\n乙\n"))
    }

    @Test
    fun `按标点分段时标点保留在段尾`() {
        val text = "帘外五更风，消受晓寒时节。"
        assertEquals(
            listOf("帘外五更风，", "消受晓寒时节。"),
            LineFormatter.splitByPunctuation(text)
        )
    }

    @Test
    fun `按标点分段时无标点则整体为一段`() {
        assertEquals(
            listOf("帘外五更风"),
            LineFormatter.splitByPunctuation("帘外五更风")
        )
    }

    @Test
    fun `按标点分段丢弃空段`() {
        assertEquals(
            listOf("甲。", "乙。"),
            LineFormatter.splitByPunctuation("甲。乙。")
        )
    }

    @Test
    fun `模式与值互相转换`() {
        LineBreakMode.entries.forEach { mode ->
            assertEquals(mode, LineBreakMode.fromValue(mode.value))
        }
        assertEquals(LineBreakMode.DEFAULT, LineBreakMode.fromValue(999))
    }
}
