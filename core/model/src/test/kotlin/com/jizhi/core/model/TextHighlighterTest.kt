package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextHighlighterTest {

    private val short = "帘外五更风，消受晓寒时节。"
    private val line = "帘外五更风，消受晓寒时节。刚剩秋辇一半，拥透帘残月。"

    @Test
    fun `短句在行首时被完整高亮`() {
        val segments = TextHighlighter.splitSegments(line, short, LineBreakMode.DEFAULT)
        assertTrue(segments.isNotEmpty())
        assertTrue(segments.first().hasHighlight)
        assertEquals("帘外五更风，消受晓寒时节。", segments.first().text)
    }

    @Test
    fun `高亮段落的区间指向短句本身`() {
        val segments = TextHighlighter.splitSegments(line, short, LineBreakMode.DEFAULT)
        val highlighted = segments.first { it.hasHighlight }
        assertEquals(0, highlighted.highlightStart)
        assertEquals(highlighted.text.length - 1, highlighted.highlightEnd)
    }

    @Test
    fun `强制换行时短句被拆成多段但每段仍高亮`() {
        val segments = TextHighlighter.splitSegments(line, short, LineBreakMode.FORCE_PUNCTUATION)
        val highlighted = segments.filter { it.hasHighlight }
        assertTrue("短句应被拆成多段", highlighted.size >= 2)
        assertTrue(highlighted.all { it.hasHighlight })
        val joined = highlighted.joinToString("") { it.text }
        assertEquals(short, joined)
    }

    @Test
    fun `短句不在该行时不产生高亮`() {
        val segments = TextHighlighter.splitSegments(
            "床前明月光，疑是地上霜。",
            short,
            LineBreakMode.DEFAULT
        )
        assertTrue(segments.none { it.hasHighlight })
    }

    @Test
    fun `短句在行中间时前后都有内容`() {
        val mid = "刚剩秋辇一半，拥透帘残月。"
        val segments = TextHighlighter.splitSegments(line, mid, LineBreakMode.DEFAULT)
        assertTrue(segments.any { it.hasHighlight })
        assertTrue(segments.size >= 2)
    }

    @Test
    fun `空高亮返回普通切分`() {
        val segments = TextHighlighter.splitSegments(line, "", LineBreakMode.DEFAULT)
        assertTrue(segments.isNotEmpty())
        assertTrue(segments.none { it.hasHighlight })
    }

    @Test
    fun `整行就是短句时整段高亮`() {
        val segments = TextHighlighter.splitSegments(short, short, LineBreakMode.DEFAULT)
        assertEquals(1, segments.size)
        assertTrue(segments.first().hasHighlight)
    }
}
