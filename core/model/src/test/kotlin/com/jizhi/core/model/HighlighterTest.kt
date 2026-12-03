package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlighterTest {

    @Test
    fun `短句在全文首行时命中精确区间`() {
        val text = "帘外五更风，消受晓寒时节。刚剩秋辇一半，拥透帘残月。"
        val range = Highlighter.find(text, "帘外五更风，消受晓寒时节。")

        assertNotNull(range)
        assertEquals("帘外五更风，消受晓寒时节。", text.substring(range!!.first, range.last + 1))
    }

    @Test
    fun `短句在全文第二行时命中精确区间`() {
        val text = "刚剩秋辇一半，拥透帘残月。帘外五更风，消受晓寒时节。"
        val range = Highlighter.find(text, "帘外五更风，消受晓寒时节。")

        assertNotNull(range)
        assertEquals("帘外五更风，消受晓寒时节。", text.substring(range!!.first, range.last + 1))
        assertTrue(range.first > 0)
    }

    @Test
    fun `短句为后半段时命中精确区间`() {
        val text = "床前明月光，疑是地上霜。举头望明月，低头思故乡。"
        val range = Highlighter.find(text, "举头望明月，低头思故乡。")

        assertNotNull(range)
        assertEquals("举头望明月，低头思故乡。", text.substring(range!!.first, range.last + 1))
    }

    @Test
    fun `不相关内容不命中`() {
        assertEquals(null, Highlighter.find("床前明月光，疑是地上霜。", "完全不相干的句子"))
    }

    @Test
    fun `空输入不命中`() {
        assertEquals(null, Highlighter.find("", "帘外五更风"))
        assertEquals(null, Highlighter.find("帘外五更风", ""))
    }

    @Test
    fun `只含标点的短句不命中`() {
        assertEquals(null, Highlighter.find("床前明月光，疑是地上霜。", "，。！"))
    }
}
