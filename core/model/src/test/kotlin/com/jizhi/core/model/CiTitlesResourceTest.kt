package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 词牌库资源的完整性校验
 *
 * 这些断言就是方案文档附录 A 的验收锚点：
 * 资源必须能被打进 APK、必须零重复、必须包含全部补齐项。
 */
class CiTitlesResourceTest {

    private val titles: CiTitles = CiTitlesLoader.loadDefault()

    @Test
    fun `词牌资源必须可加载`() {
        assertTrue(
            "词牌库为空，说明 ci_titles.json 没有被打进产物",
            titles.titles.isNotEmpty()
        )
    }

    @Test
    fun `词牌名必须零重复`() {
        val dto = CiTitlesLoader::class.java
            .getResourceAsStream(CiTitlesLoader.RESOURCE_PATH)!!
            .use { CiTitlesLoader.load(it) }
        assertEquals(dto.titles.size, dto.titles.toSet().size)
    }

    @Test
    fun `必须包含全部补齐的高频词牌`() {
        val missing = REQUIRED_TITLES.filter { it !in titles.titles }
        assertTrue("缺少词牌: $missing", missing.isEmpty())
    }

    @Test
    fun `别名的键必须都在词牌名中`() {
        val orphan = titles.variants.keys.filter { it !in titles.titles }
        assertTrue("孤立的别名: $orphan", orphan.isEmpty())
    }

    @Test
    fun `词牌库规模不低于基线`() {
        assertTrue(
            "词牌数量 ${titles.titles.size} 低于基线 $BASELINE_SIZE",
            titles.titles.size >= BASELINE_SIZE
        )
    }

    @Test
    fun `高频词牌应当被识别为词`() {
        val detector = PoemTypeDetector(titles)
        assertEquals(PoemType.CI, detector.detect("浪淘沙", "帘外五更风，消受晓寒时节。"))
        assertEquals(PoemType.CI, detector.detect("瑞鹤仙", "帘外五更风，消受晓寒时节。"))
        assertEquals(PoemType.CI, detector.detect("解语花", "帘外五更风，消受晓寒时节。"))
    }

    companion object {
        /** 附录 A：必须补齐的 38 个高频词牌 */
        private val REQUIRED_TITLES = """
            一丛花令 三姝媚 东风第一枝 中兴乐 传言玉女 夜合花 婆罗门引 寿楼春
            帝台春 庆春宫 归田乐 拜星月慢 月上海棠 望春楼 桃源忆故人 洞仙春
            洞仙歌 浪淘沙 浪淘沙令 潇湘夜雨 琐窗寒 瑞鹤仙 瑞龙吟 石州慢 破阵乐
            祝英台近 解语花 调笑令 迷神引 醉蓬莱 采茶歌 采莲令 采莲子 金盏子
            隔浦莲近拍 雨中慢 雨中花 霜天晓角
        """.split(Regex("\\s+")).filter {
            it.isNotBlank()
        }

        /** 词牌数量基线 */
        private const val BASELINE_SIZE = 1237
    }
}
