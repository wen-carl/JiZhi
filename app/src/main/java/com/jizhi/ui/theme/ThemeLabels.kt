package com.jizhi.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jizhi.R
import com.jizhi.core.model.BackgroundColorOption
import com.jizhi.core.model.FontId
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.HistoryKeepCountOptions
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.core.model.UpdateIntervalOptions
import com.jizhi.core.model.WidgetColors
import com.jizhi.ui.customtheme.ThemeSlot

/**
 * 枚举的本地化显示名
 *
 * core:model 是纯 JVM 模块，不能引用 app 的 R.string，
 * 因此显示名统一放在这一层映射。
 */

@Composable
fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_mode_follow_system)
    ThemeMode.LIGHT -> stringResource(R.string.theme_mode_light)
    ThemeMode.DARK -> stringResource(R.string.theme_mode_dark)
}

@Composable
fun PaletteId.label(): String = when (this) {
    PaletteId.WALLPAPER -> stringResource(R.string.theme_palette_wallpaper)
    PaletteId.QINGHUA -> stringResource(R.string.theme_palette_qinghua)
    PaletteId.YANZHI -> stringResource(R.string.theme_palette_yanzhi)
    PaletteId.ZHUANSHA -> stringResource(R.string.theme_palette_zhuansha)
    PaletteId.ZHUQING -> stringResource(R.string.theme_palette_zhuqing)
    PaletteId.DUNHUANG -> stringResource(R.string.theme_palette_dunhuang)
    PaletteId.QIUXIANG -> stringResource(R.string.theme_palette_qiuxiang)
    PaletteId.CUSTOM -> stringResource(R.string.theme_palette_custom)
}

@Composable
fun LineBreakMode.label(): String = when (this) {
    LineBreakMode.DEFAULT -> stringResource(R.string.line_break_default)
    LineBreakMode.AUTO_PUNCTUATION -> stringResource(R.string.line_break_auto)
    LineBreakMode.FORCE_PUNCTUATION -> stringResource(R.string.line_break_force)
}

@Composable
fun LineBreakMode.description(): String = when (this) {
    LineBreakMode.DEFAULT -> stringResource(R.string.line_break_default_desc)
    LineBreakMode.AUTO_PUNCTUATION -> stringResource(R.string.line_break_auto_desc)
    LineBreakMode.FORCE_PUNCTUATION -> stringResource(R.string.line_break_force_desc)
}

@Composable
fun ThemeSlot.label(): String = when (this) {
    ThemeSlot.PRIMARY -> stringResource(R.string.slot_primary)
    ThemeSlot.SECONDARY -> stringResource(R.string.slot_secondary)
    ThemeSlot.TERTIARY -> stringResource(R.string.slot_tertiary)
    ThemeSlot.BACKGROUND -> stringResource(R.string.slot_background)
}

@Composable
fun ThemeSlot.description(): String = when (this) {
    ThemeSlot.PRIMARY -> stringResource(R.string.slot_primary_desc)
    ThemeSlot.SECONDARY -> stringResource(R.string.slot_secondary_desc)
    ThemeSlot.TERTIARY -> stringResource(R.string.slot_tertiary_desc)
    ThemeSlot.BACKGROUND -> stringResource(R.string.slot_background_desc)
}

/**
 * 字体显示名
 *
 * 自定义字体的名字是文件名，无需本地化。
 */
@Composable
fun FontOption.label(): String = id.toFontLabel()

/**
 * 颜色显示名
 *
 * 按色值反查预设名；自定义色统一显示「自定义」。
 */
@Composable
fun BackgroundColorOption.label(): String = when (color) {
    WidgetColors.TRANSPARENT -> stringResource(R.string.color_transparent)
    WidgetColors.WHITE -> stringResource(R.string.color_white)
    WidgetColors.BLACK -> stringResource(R.string.color_black)
    WidgetColors.LIGHT_GRAY -> stringResource(R.string.color_light_gray)
    WidgetColors.DARK_GRAY -> stringResource(R.string.color_dark_gray)
    WidgetColors.LIGHT_BLUE -> stringResource(R.string.color_light_blue)
    WidgetColors.LIGHT_GREEN -> stringResource(R.string.color_light_green)
    WidgetColors.LIGHT_YELLOW -> stringResource(R.string.color_light_yellow)
    WidgetColors.LIGHT_PINK -> stringResource(R.string.color_light_pink)
    WidgetColors.LIGHT_PURPLE -> stringResource(R.string.color_light_purple)
    WidgetColors.SEMI_BLACK -> stringResource(R.string.color_semi_black)
    WidgetColors.SEMI_WHITE -> stringResource(R.string.color_semi_white)
    WidgetColors.LIGHT_RED -> stringResource(R.string.color_light_red)
    WidgetColors.GOLD -> stringResource(R.string.color_gold)
    // 文字色预设与背景色预设不是同一组色值 —— 下面三个只出现在文字色里，
    // 漏掉就会 fallthrough 到「自定义颜色」，把内置预设说成自定义
    WidgetColors.LIGHT_GRAY_TEXT -> stringResource(R.string.color_light_gray)
    WidgetColors.LIGHT_BLUE_TEXT -> stringResource(R.string.color_light_blue)
    WidgetColors.LIGHT_GREEN_TEXT -> stringResource(R.string.color_light_green)
    else -> stringResource(R.string.custom_color)
}

/**
 * 更新周期的显示名
 */
@Composable
fun updateIntervalLabel(hours: Float): String = when (hours) {
    UpdateIntervalOptions.FIFTEEN_MINUTES -> stringResource(R.string.interval_15_min)
    UpdateIntervalOptions.THIRTY_MINUTES -> stringResource(R.string.interval_30_min)
    UpdateIntervalOptions.ONE_HOUR -> stringResource(R.string.interval_1_hour)
    UpdateIntervalOptions.TWO_HOURS -> stringResource(R.string.interval_2_hours)
    UpdateIntervalOptions.THREE_HOURS -> stringResource(R.string.interval_3_hours)
    UpdateIntervalOptions.SIX_HOURS -> stringResource(R.string.interval_6_hours)
    UpdateIntervalOptions.EIGHT_HOURS -> stringResource(R.string.interval_8_hours)
    UpdateIntervalOptions.ONE_DAY -> stringResource(R.string.interval_1_day)
    UpdateIntervalOptions.NEVER -> stringResource(R.string.interval_never)
    else -> stringResource(R.string.interval_1_hour)
}

/**
 * 历史保留条数的显示名
 */
@Composable
fun keepCountLabel(count: Int): String = when (count) {
    HistoryKeepCountOptions.HUNDRED -> stringResource(R.string.keep_count_100)
    HistoryKeepCountOptions.TWO_HUNDRED -> stringResource(R.string.keep_count_200)
    HistoryKeepCountOptions.FIVE_HUNDRED -> stringResource(R.string.keep_count_500)
    HistoryKeepCountOptions.ONE_THOUSAND -> stringResource(R.string.keep_count_1000)
    HistoryKeepCountOptions.FOREVER -> stringResource(R.string.keep_count_forever)
    else -> stringResource(R.string.keep_count_500)
}

/**
 * 字体 id 的显示名
 *
 * 自定义字体的 id 前缀是 [FontId.CUSTOM_PREFIX]，显示为文件名或「自定义字体」。
 */
@Composable
fun String.toFontLabel(): String = when (this) {
    FontId.DEFAULT -> stringResource(R.string.font_default)
    FontId.SANS_SERIF -> stringResource(R.string.font_sans_serif)
    FontId.SERIF -> stringResource(R.string.font_serif)
    FontId.MONOSPACE -> stringResource(R.string.font_monospace)
    else -> stringResource(R.string.font_custom)
}
