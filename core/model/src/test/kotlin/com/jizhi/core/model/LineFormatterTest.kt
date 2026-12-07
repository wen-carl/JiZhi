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
    fun `智能换行在放不下时才断行`() {
        val content = "常记溪亭日暮，沉醉不知归路。兴尽晚回舟，误入藕花深处。"
        val formatted = LineFormatter.format(content, LineBreakMode.AUTO_PUNCTUATION, charsPerLine = 15)
        assertEquals("常记溪亭日暮，沉醉不知归路。\n兴尽晚回舟，误入藕花深处。", formatted)
    }

    @Test
    fun `智能换行对短内容不做处理`() {
        val content = "帘外五更风，消受晓寒时节。"
        assertEquals(content, LineFormatter.format(content, LineBreakMode.AUTO_PUNCTUATION, charsPerLine = 15))
    }

    @Test
    fun `按断行标点分段时标点保留在段尾`() {
        val text = "帘外五更风，消受晓寒时节。"
        assertEquals(
            listOf("帘外五更风，", "消受晓寒时节。"),
            LineFormatter.splitAtBreakable(text)
        )
    }

    @Test
    fun `按断行标点分段时无标点则整体为一段`() {
        assertEquals(
            listOf("帘外五更风"),
            LineFormatter.splitAtBreakable("帘外五更风")
        )
    }

    @Test
    fun `按断行标点分段时切分结果与原文逐字相同`() {
        val text = "甲。乙！丙？丁，戊；己：庚、辛"
        assertEquals(text, LineFormatter.splitAtBreakable(text).joinToString(""))
    }

    @Test
    fun `按真实宽度断行时默认模式按换行符分段`() {
        assertEquals(
            listOf("甲", "乙"),
            LineFormatter.breakIntoLines("甲\n\n乙\n", LineBreakMode.DEFAULT)
        )
    }

    @Test
    fun `按真实宽度断行时强制模式按标点分段`() {
        assertEquals(
            listOf("帘外五更风，", "消受晓寒时节。", "刚剩秋辇一半。"),
            LineFormatter.breakIntoLines(
                "帘外五更风，消受晓寒时节。刚剩秋辇一半。",
                LineBreakMode.FORCE_PUNCTUATION
            )
        )
    }

    @Test
    fun `按真实宽度断行时智能模式在放不下处断开`() {
        val lines = LineFormatter.breakIntoLines(
            "常记溪亭日暮，沉醉不知归路。兴尽晚回舟，误入藕花深处。",
            LineBreakMode.AUTO_PUNCTUATION
        ) { text -> text.length <= 15 }
        assertEquals(listOf("常记溪亭日暮，沉醉不知归路。", "兴尽晚回舟，误入藕花深处。"), lines)
    }

    @Test
    fun `按真实宽度断行时整段无标点不硬切`() {
        val text = "一二三四五六七八九十十一二"
        val lines = LineFormatter.breakIntoLines(
            text,
            LineBreakMode.AUTO_PUNCTUATION
        ) { segment -> segment.length <= 5 }
        assertEquals(listOf(text), lines)
    }

    @Test
    fun `按真实宽度断行时放得下就不断`() {
        val tight = LineFormatter.breakIntoLines(
            "常记溪亭日暮，沉醉不知归路。兴尽晚回舟，误入藕花深处。",
            LineBreakMode.AUTO_PUNCTUATION
        ) { segment -> segment.length <= 10 }
        assertEquals(listOf("常记溪亭日暮，", "沉醉不知归路。", "兴尽晚回舟，", "误入藕花深处。"), tight)
    }

    @Test
    fun `模式与值互相转换`() {
        LineBreakMode.entries.forEach { mode ->
            assertEquals(mode, LineBreakMode.fromValue(mode.value))
        }
        assertEquals(LineBreakMode.DEFAULT, LineBreakMode.fromValue(999))
    }
}
