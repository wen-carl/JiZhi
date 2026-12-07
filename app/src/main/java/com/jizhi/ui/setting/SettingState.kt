package com.jizhi.ui.setting

import com.jizhi.LanguageConstants
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode

data class SettingState(
    val selectedInterval: Float = 1f,
    val historyKeepCount: Int = 500,
    val selectedLineBreakMode: Int = 0,
    val backgroundColor: Int = 0,
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: PaletteId = PaletteId.WALLPAPER,
    val selectedFontId: String = "serif",
    val fontOptions: List<FontOption> = emptyList(),
    /**
     * 当前语言，取值同 [LanguageConstants.Language]
     *
     * 默认值用常量而非字面量 —— 两处各写一个 "system" 迟早会漂移。
     */
    val currentLanguage: String = LanguageConstants.DEFAULT_LANGUAGE,
    val showIntervalSheet: Boolean = false,
    val showKeepCountSheet: Boolean = false,
    val showThemePaletteSheet: Boolean = false,
    val showColorSheet: Boolean = false,
    val showTextColorSheet: Boolean = false,
    val showCustomColorDialog: Boolean = false,
    val showCustomTextColorDialog: Boolean = false,
    val showFontSheet: Boolean = false,
    val showAddFontDialog: Boolean = false
) {
    companion object {
        fun initial() = SettingState()
    }
}
