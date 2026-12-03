package com.jizhi.ui.setting

import com.jizhi.core.model.FontOption
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode

data class SettingState(
    val selectedInterval: Float = 1f,
    val historyKeepCount: Int = 500,
    val selectedLineBreakMode: Int = 0,
    val backgroundColor: Int = 0,
    val selectedColorName: String = "透明",
    val textColor: Int = 0xFFFFFFFF.toInt(),
    val selectedTextColorName: String = "纯白",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: PaletteId = PaletteId.WALLPAPER,
    val selectedFontId: String = "serif",
    val selectedFontName: String = "衬线体",
    val fontOptions: List<FontOption> = emptyList(),
    val showIntervalSheet: Boolean = false,
    val showKeepCountSheet: Boolean = false,
    val showThemeModeSheet: Boolean = false,
    val showThemePaletteSheet: Boolean = false,
    val showLineBreakSheet: Boolean = false,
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
