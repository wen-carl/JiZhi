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
    fun `只有开头几个字相同的无关句子不命中`() {
        // 「峨眉山月」在句中确实出现，但短句的后续对不上 ——
        // 只对上四个字就高亮，会把不相干的句子也标上
        assertEquals(
            null,
            Highlighter.find("长安大道横九天，峨眉山月照秦川。", "峨眉山月还送君，风吹西到长安陌。")
        )
    }

    @Test
    fun `短句缺字时回退仍能命中`() {
        val range = Highlighter.find("帘外五更风消受晓寒节", "帘外五更风消受晓寒时节")
        assertNotNull(range)
    }

    @Test
    fun `短句开头含标点且缺字时回退仍能命中`() {
        // 短句前 4 个字符里夹着标点：回退取的是「前 4 个字」而不是「前 4 个字符」，
        // 否则续接核对会从第 5 个字开始数，漏掉第 4 个字而误判为对不上
        val text = "帘外五更风消受晓寒节"
        val range = Highlighter.find(text, "，帘外五更风消受晓寒时节")

        assertNotNull(range)
        assertEquals("帘外五更", text.substring(range!!.first, range.last + 1))
    }

    @Test
    fun `短句开头含标点且后续对不上时不命中`() {
        assertEquals(
            null,
            Highlighter.find("帘外五更X消受晓寒节", "，帘外五更风消受晓寒时节")
        )
    }

    @Test
    fun `只含标点的短句不命中`() {
        assertEquals(null, Highlighter.find("床前明月光，疑是地上霜。", "，。！"))
    }
}
