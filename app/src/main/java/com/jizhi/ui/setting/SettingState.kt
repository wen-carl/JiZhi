package com.jizhi.ui.setting

import com.jizhi.LanguageConstants
import com.jizhi.core.model.FontId
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.HistoryKeepCountOptions
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.core.model.UpdateIntervalOptions
import com.jizhi.core.model.WidgetColors

data class SettingState(
    val selectedInterval: Float = UpdateIntervalOptions.DEFAULT_HOURS,
    val historyKeepCount: Int = HistoryKeepCountOptions.DEFAULT,
    val selectedLineBreakMode: Int = LineBreakMode.DEFAULT.value,
    val backgroundColor: Int = WidgetColors.TRANSPARENT,
    val textColor: Int = WidgetColors.WHITE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: PaletteId = PaletteId.WALLPAPER,
    val selectedFontId: String = FontId.SERIF,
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
