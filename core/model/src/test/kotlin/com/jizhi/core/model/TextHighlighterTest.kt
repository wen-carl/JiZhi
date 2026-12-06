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
        // 高亮是着色，不该把行切开 —— 整行仍然是一个片段
        assertEquals(1, segments.size)
        assertEquals(line, segments.first().text)
    }

    @Test
    fun `高亮段落的区间指向短句本身`() {
        val segments = TextHighlighter.splitSegments(line, short, LineBreakMode.DEFAULT)
        val highlighted = segments.first { it.hasHighlight }
        assertEquals(0, highlighted.highlightStart)
        assertEquals(short.length - 1, highlighted.highlightEnd)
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
    fun `短句在行中间时高亮区间指向短句本身`() {
        val mid = "刚剩秋辇一半，拥透帘残月。"
        val segments = TextHighlighter.splitSegments(line, mid, LineBreakMode.DEFAULT)
        val highlighted = segments.first { it.hasHighlight }
        assertEquals(
            mid,
            highlighted.text.substring(highlighted.highlightStart, highlighted.highlightEnd + 1)
        )
    }

    @Test
    fun `高亮不该把一行拆成多段`() {
        // 短句只与这一行前四个字相同 —— 那是误命中，不是短句的落点。
        // 即便命中了，高亮也只是着色，不该把这一行拆开。
        val other = "长安大道横九天，峨眉山月照秦川。"
        val segments = TextHighlighter.splitSegments(
            other,
            "峨眉山月还送君，风吹西到长安陌。",
            LineBreakMode.DEFAULT
        )
        assertEquals("高亮是着色，不该影响断行", 1, segments.size)
    }

    @Test
    fun `只有开头几个字相同的无关句子不会被误高亮`() {
        val other = "长安大道横九天，峨眉山月照秦川。"
        val segments = TextHighlighter.splitSegments(
            other,
            "峨眉山月还送君，风吹西到长安陌。",
            LineBreakMode.DEFAULT
        )
        assertTrue(segments.none { it.hasHighlight })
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
