package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PoemTypeDetectorTest {

    private val detector = PoemTypeDetector(
        CiTitles(
            titles = setOf("好事近", "如梦令", "春晓", "相思"),
            variants = mapOf("忆仙姿" to "如梦令")
        )
    )

    // ---------- 规则1：标题带副标题 ----------

    @Test
    fun `标题带副标题时判为词`() {
        val content = "帘外五更风，消受晓寒时节。\n刚剩秋辇一半，拥透帘残月。"
        assertEquals(PoemType.CI, detector.detect("好事近·帘外五更风", content))
    }

    @Test
    fun `标题后跟分隔符时命中词牌`() {
        assertTrue(detector.matchesCiTitleWithSeparator("好事近·帘外五更风"))
        assertTrue(detector.matchesCiTitleWithSeparator("好事近（帘外五更风）"))
    }

    @Test
    fun `标题后跟普通文字时不命中词牌`() {
        assertFalse(detector.matchesCiTitleWithSeparator("好事近随笔"))
    }

    // ---------- 规则2：正文句长参差 ----------

    @Test
    fun `句长参差时判为词`() {
        val content = "常记溪亭日暮，沉醉不知归路。\n兴尽晚回舟，误入藕花深处。"
        assertEquals(PoemType.CI, detector.detect("如梦令", content))
    }

    @Test
    fun `句长极差等于阈值时不算参差`() {
        // 两句相差 2 字不算参差（阈值 > 2）
        val content = "床前明月光，疑是地上霜。\n举头望明月，低头思故乡。"
        assertFalse(detector.hasVaryingLineLength(content))
    }

    @Test
    fun `标题等于词牌名且正文整齐时判为诗`() {
        // 「春晓」既是诗名也是词牌名 —— 整齐的正文说明它是诗
        val content = "春眠不觉晓，处处闻啼鸟。\n夜来风雨声，花落知多少。"
        assertEquals(PoemType.POEM, detector.detect("春晓", content))
    }

    @Test
    fun `标题等于词牌名且正文参差时判为词`() {
        val content = "常记溪亭日暮，沉醉不知归路。\n兴尽晚回舟，误入藕花深处。"
        assertEquals(PoemType.CI, detector.detect("如梦令", content))
    }

    @Test
    fun `标题等于词牌名且无正文时判为词`() {
        assertEquals(PoemType.CI, detector.detect("好事近", ""))
    }

    // ---------- 别体 ----------

    @Test
    fun `命中词牌别体时判为词`() {
        val content = "常记溪亭日暮，沉醉不知归路。\n兴尽晚回舟，误入藕花深处。"
        assertEquals(PoemType.CI, detector.detect("忆仙姿", content))
    }

    // ---------- 诗句 ----------

    @Test
    fun `每句等长的诗句判为诗`() {
        val content = "床前明月光，疑是地上霜。\n举头望明月，低头思故乡。"
        assertEquals(PoemType.POEM, detector.detect("静夜思", content))
    }

    @Test
    fun `标题为空且正文为空时判为诗`() {
        assertEquals(PoemType.POEM, detector.detect("", ""))
    }

    @Test
    fun `完全等于词牌名的判定`() {
        assertTrue(detector.matchesCiTitle("好事近"))
        assertFalse(detector.matchesCiTitle("好事近·帘外五更风"))
    }
}
