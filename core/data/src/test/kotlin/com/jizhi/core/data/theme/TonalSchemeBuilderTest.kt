package com.jizhi.core.data.theme

import com.jizhi.core.model.ColorRole
import com.jizhi.core.model.Contrast
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.PresetPalettes
import com.jizhi.core.model.ThemeSeeds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TonalSchemeBuilderTest {

    private fun build(seeds: ThemeSeeds, dark: Boolean) = TonalSchemeBuilder.build(seeds, dark)

    @Test
    fun `所有角色都被赋值`() {
        val colors = build(PresetPalettes.QINGHUA, dark = false)
        ColorRole.entries.forEach { role ->
            assertNotNull("角色 $role 未赋值", colors[role])
        }
    }

    @Test
    fun `亮暗两套产出不同的主色`() {
        val light = build(PresetPalettes.QINGHUA, dark = false)
        val dark = build(PresetPalettes.QINGHUA, dark = true)
        assertTrue(light[ColorRole.PRIMARY] != dark[ColorRole.PRIMARY])
    }

    @Test
    fun `亮色模式下主色比背景深`() {
        val colors = build(PresetPalettes.QINGHUA, dark = false)
        val primary = colors.require(ColorRole.PRIMARY)
        val surface = colors.require(ColorRole.SURFACE)
        assertTrue(
            "亮色模式主色应比表面深",
            Contrast.luminance(primary) < Contrast.luminance(surface)
        )
    }

    @Test
    fun `暗色模式下主色比背景亮`() {
        val colors = build(PresetPalettes.QINGHUA, dark = true)
        val primary = colors.require(ColorRole.PRIMARY)
        val surface = colors.require(ColorRole.SURFACE)
        assertTrue(
            "暗色模式主色应比表面亮",
            Contrast.luminance(primary) > Contrast.luminance(surface)
        )
    }

    @Test
    fun `六套预设派生后的主色与底色都达到 AA 对比度`() {
        PresetPalettes.all.forEach { (id, seeds) ->
            listOf(false, true).forEach { dark ->
                val colors = build(seeds, dark)
                val primary = colors.require(ColorRole.PRIMARY)
                val onPrimary = colors.require(ColorRole.ON_PRIMARY)
                val surface = colors.require(ColorRole.SURFACE)
                val onSurface = colors.require(ColorRole.ON_SURFACE)

                val mode = if (dark) "暗色" else "亮色"
                assertTrue(
                    "预设 $id 的 $mode 模式 primary/onPrimary 对比度不足",
                    Contrast.ratio(primary, onPrimary) >= Contrast.RATIO_AA
                )
                assertTrue(
                    "预设 $id 的 $mode 模式 primary/surface 对比度不足",
                    Contrast.ratio(primary, surface) >= Contrast.RATIO_AA
                )
                assertTrue(
                    "预设 $id 的 $mode 模式 onSurface/surface 对比度不足",
                    Contrast.ratio(onSurface, surface) >= Contrast.RATIO_AA
                )
            }
        }
    }

    @Test
    fun `全透明种子色不会崩溃`() {
        val seeds = ThemeSeeds(
            primary = 0x00000000,
            secondary = 0x00000000,
            tertiary = 0x00000000,
            background = 0x00000000
        )
        val colors = build(seeds, dark = false)
        assertNotNull(colors[ColorRole.PRIMARY])
    }

    @Test
    fun `自定义的任意种子色也能派生出合法配色`() {
        val seeds = ThemeSeeds(
            primary = 0xFF7B1FA2.toInt(),
            secondary = 0xFF00897B.toInt(),
            tertiary = 0xFFFF6F00.toInt(),
            background = 0xFFF5F5F5.toInt()
        )
        val colors = build(seeds, dark = false)
        val primary = colors.require(ColorRole.PRIMARY)
        val onPrimary = colors.require(ColorRole.ON_PRIMARY)
        assertTrue(Contrast.ratio(primary, onPrimary) >= Contrast.RATIO_AA)
    }

    @Test
    fun `六套预设的标识与种子一一对应`() {
        PresetPalettes.all.forEach { (id, seeds) ->
            assertEquals(seeds, PresetPalettes.seedsOf(id))
        }
        assertEquals(null, PresetPalettes.seedsOf(PaletteId.CUSTOM))
    }
}
