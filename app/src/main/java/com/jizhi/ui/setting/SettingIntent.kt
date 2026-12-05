package com.jizhi.ui.setting

import com.jizhi.core.model.FontOption
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode

/**
 * 设置页意图
 *
 * 分两类：
 *
 * - **用户意图**：由界面派发 —— 读设置、改设置、开关各类弹层、返回。
 * - **内部意图**：副作用的结果回灌 —— 设置已读回、各项已落盘、字体已添加、语言已切换。
 *
 * 内部意图的存在是为了让**全部状态迁移落在一个纯函数里**
 * （见 [SettingViewModel.reduce]）：异步操作的结果不再直接改状态，
 * 而是作为新的意图重新进来。这样状态机不依赖协程与 IO，可以直接单测。
 */
sealed interface SettingIntent {

    /** 读取设置 */
    data object LoadSettings : SettingIntent

    /** 修改自动更新间隔（小时） */
    data class UpdateInterval(val hours: Float) : SettingIntent

    /** 修改历史记录保留条数 */
    data class UpdateHistoryKeepCount(val count: Int) : SettingIntent

    /** 切换亮暗模式 */
    data class UpdateThemeMode(val mode: ThemeMode) : SettingIntent

    /** 切换配色主题 */
    data class UpdateThemePalette(val palette: PaletteId) : SettingIntent

    /** 修改换行显示方式 */
    data class UpdateLineBreakMode(val mode: Int) : SettingIntent

    /** 修改小组件背景色 */
    data class UpdateBackgroundColor(val color: Int) : SettingIntent

    /** 修改小组件文字色 */
    data class UpdateTextColor(val color: Int) : SettingIntent

    /** 修改字体 */
    data class UpdateFont(val fontId: String) : SettingIntent

    /** 添加自定义字体 */
    data class AddCustomFont(val fontPath: String) : SettingIntent

    /** 切换语言 */
    data class SetLanguage(val language: String) : SettingIntent

    /** 返回上一页 */
    data object NavigateBack : SettingIntent

    data object ShowIntervalSheet : SettingIntent
    data object HideIntervalSheet : SettingIntent
    data object ShowKeepCountSheet : SettingIntent
    data object HideKeepCountSheet : SettingIntent
    data object ShowThemeModeSheet : SettingIntent
    data object HideThemeModeSheet : SettingIntent
    data object ShowThemePaletteSheet : SettingIntent
    data object HideThemePaletteSheet : SettingIntent
    data object ShowLineBreakSheet : SettingIntent
    data object HideLineBreakSheet : SettingIntent
    data object ShowColorSheet : SettingIntent
    data object HideColorSheet : SettingIntent
    data object ShowTextColorSheet : SettingIntent
    data object HideTextColorSheet : SettingIntent
    data object ShowCustomColorDialog : SettingIntent
    data object HideCustomColorDialog : SettingIntent
    data object ShowCustomTextColorDialog : SettingIntent
    data object HideCustomTextColorDialog : SettingIntent
    data object ShowFontSheet : SettingIntent
    data object HideFontSheet : SettingIntent
    data object ShowAddFontDialog : SettingIntent
    data object HideAddFontDialog : SettingIntent

    // ---------- 内部意图：副作用结果回灌 ----------

    /** 设置已从偏好存储读回 */
    data class SettingsLoaded(
        val selectedInterval: Float,
        val historyKeepCount: Int,
        val themeMode: ThemeMode,
        val themePalette: PaletteId,
        val selectedLineBreakMode: Int,
        val backgroundColor: Int,
        val textColor: Int,
        val fontOptions: List<FontOption>,
        val selectedFontId: String
    ) : SettingIntent

    /** 更新间隔已落盘 */
    data class IntervalUpdated(val hours: Float) : SettingIntent

    /** 历史保留条数已落盘并完成清理 */
    data class KeepCountUpdated(val count: Int) : SettingIntent

    /** 主题模式已生效 */
    data class ThemeModeUpdated(val mode: ThemeMode) : SettingIntent

    /** 配色主题已生效 */
    data class ThemePaletteUpdated(val palette: PaletteId) : SettingIntent

    /** 换行方式已落盘 */
    data class LineBreakModeUpdated(val mode: Int) : SettingIntent

    /** 背景色已落盘 */
    data class BackgroundColorUpdated(val color: Int) : SettingIntent

    /** 文字色已落盘 */
    data class TextColorUpdated(val color: Int) : SettingIntent

    /** 字体已落盘 */
    data class FontUpdated(val fontId: String) : SettingIntent

    /** 自定义字体已添加 */
    data object CustomFontAdded : SettingIntent

    /** 语言已切换 */
    data object LanguageChanged : SettingIntent
}
