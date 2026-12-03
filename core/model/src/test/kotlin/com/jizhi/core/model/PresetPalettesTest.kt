package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetPalettesTest {

    @Test
    fun `六套预设齐备`() {
        assertEquals(6, PresetPalettes.all.size)
        listOf(
            PaletteId.QINGHUA,
            PaletteId.YANZHI,
            PaletteId.ZHUANSHA,
            PaletteId.ZHUQING,
            PaletteId.DUNHUANG,
            PaletteId.QIUXIANG
        ).forEach { id ->
            assertNotNull("缺少预设 $id", PresetPalettes.seedsOf(id))
        }
    }

    @Test
    fun `跟随壁纸与自定义没有预设色`() {
        assertNull(PresetPalettes.seedsOf(PaletteId.WALLPAPER))
        assertNull(PresetPalettes.seedsOf(PaletteId.CUSTOM))
    }

    @Test
    fun `每套预设的四个槽位颜色都不重复`() {
        PresetPalettes.all.forEach { (id, seeds) ->
            val values = listOf(
                seeds.primary, seeds.secondary, seeds.tertiary, seeds.background
            )
            assertEquals("预设 $id 的槽位颜色有重复", 4, values.toSet().size)
        }
    }

    @Test
    fun `每套预设的纸面色都足够浅以承载正文`() {
        // 纸面色是 App 底色，必须足够浅（亮色模式）。
        // 注意：主色与底色的最终对比度由派生后的 tone 决定，
        // 断言在 core:data 的 TonalSchemeBuilderTest 里。
        PresetPalettes.all.forEach { (id, seeds) ->
            val luminance = Contrast.luminance(seeds.background)
            assertTrue(
                "预设 $id 的纸面色过暗（亮度 $luminance）",
                luminance >= 0.85
            )
        }
    }

    @Test
    fun `每套预设的槽位都是不透明色`() {
        PresetPalettes.all.forEach { (id, seeds) ->
            listOf(
                seeds.primary, seeds.secondary, seeds.tertiary, seeds.background
            ).forEach { color ->
                assertEquals("预设 $id 存在透明色", 0xFF, (color shr 24) and 0xFF)
            }
        }
    }

    @Test
    fun `枚举值与显示名互转`() {
        ThemeMode.entries.forEach {
            assertEquals(it, ThemeMode.fromValue(it.value))
        }
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromValue("unknown"))

        PaletteId.entries.forEach {
            assertEquals(it, PaletteId.fromValue(it.value))
        }
        assertEquals(PaletteId.WALLPAPER, PaletteId.fromValue("unknown"))
    }
}
