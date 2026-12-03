package com.jizhi.ui.theme

import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.core.model.ThemeSeeds

/**
 * 主题配置
 *
 * @param mode 亮暗模式
 * @param palette 配色主题
 * @param customSeeds 自定义配色（仅 [PaletteId.CUSTOM] 生效）
 */
data class ThemeConfig(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val palette: PaletteId = PaletteId.WALLPAPER,
    val customSeeds: ThemeSeeds = ThemeSeeds.DEFAULT
) {
    companion object {
        val DEFAULT = ThemeConfig()
    }
}
