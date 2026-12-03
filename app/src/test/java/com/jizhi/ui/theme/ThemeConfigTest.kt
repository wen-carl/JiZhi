package com.jizhi.ui.theme

import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.core.model.ThemeSeeds
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeConfigTest {

    @Test
    fun `默认配置是跟随壁纸与跟随系统`() {
        val config = ThemeConfig.DEFAULT
        assertEquals(ThemeMode.SYSTEM, config.mode)
        assertEquals(PaletteId.WALLPAPER, config.palette)
    }

    @Test
    fun `种子色序列化后可往返`() {
        val seeds = ThemeSeeds(
            primary = 0xFF1E5AA8.toInt(),
            secondary = 0xFF4A90D9.toInt(),
            tertiary = 0xFFC56A2A.toInt(),
            background = 0xFFF2F5F7.toInt()
        )
        val json = ThemeManager.serializeSeeds(seeds)
        assertEquals(seeds, ThemeManager.parseSeeds(json))
    }

    @Test
    fun `非法的种子色 JSON 回退到默认值`() {
        assertEquals(ThemeSeeds.DEFAULT, ThemeManager.parseSeeds("not-json"))
        assertEquals(ThemeSeeds.DEFAULT, ThemeManager.parseSeeds(""))
    }
}
