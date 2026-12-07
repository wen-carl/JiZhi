package com.jizhi.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jizhi.R
import com.jizhi.core.model.BackgroundColorOption
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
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
fun FontOption.label(): String = when (id) {
    "default" -> stringResource(R.string.font_default)
    "sans_serif" -> stringResource(R.string.font_sans_serif)
    "serif" -> stringResource(R.string.font_serif)
    "monospace" -> stringResource(R.string.font_monospace)
    else -> stringResource(R.string.font_custom)
}

/**
 * 颜色显示名
 *
 * 按色值反查预设名；自定义色统一显示「自定义」。
 */
@Composable
fun BackgroundColorOption.label(): String = when (color) {
    0x00000000.toInt() -> stringResource(R.string.color_transparent)
    0xFFFFFFFF.toInt() -> stringResource(R.string.color_white)
    0xFF000000.toInt() -> stringResource(R.string.color_black)
    0xFFF5F5F5.toInt() -> stringResource(R.string.color_light_gray)
    0xFF333333.toInt() -> stringResource(R.string.color_dark_gray)
    0xFFE3F2FD.toInt() -> stringResource(R.string.color_light_blue)
    0xFFE8F5E9.toInt() -> stringResource(R.string.color_light_green)
    0xFFFFFDE7.toInt() -> stringResource(R.string.color_light_yellow)
    0xFFFCE4EC.toInt() -> stringResource(R.string.color_light_pink)
    0xFFF3E5F5.toInt() -> stringResource(R.string.color_light_purple)
    0x80000000.toInt() -> stringResource(R.string.color_semi_black)
    0x80FFFFFF.toInt() -> stringResource(R.string.color_semi_white)
    0xFFFFCDD2.toInt() -> stringResource(R.string.color_light_red)
    0xFFFFD54F.toInt() -> stringResource(R.string.color_gold)
    // 文字色预设与背景色预设不是同一组色值 —— 下面三个只出现在文字色里，
    // 漏掉就会 fallthrough 到「自定义颜色」，把内置预设说成自定义
    0xFFE0E0E0.toInt() -> stringResource(R.string.color_light_gray)
    0xFFBBDEFB.toInt() -> stringResource(R.string.color_light_blue)
    0xFFC8E6C9.toInt() -> stringResource(R.string.color_light_green)
    else -> stringResource(R.string.custom_color)
}

/**
 * 更新周期的显示名
 */
@Composable
fun updateIntervalLabel(hours: Float): String = when (hours) {
    0.25f -> stringResource(R.string.interval_15_min)
    0.5f -> stringResource(R.string.interval_30_min)
    1f -> stringResource(R.string.interval_1_hour)
    2f -> stringResource(R.string.interval_2_hours)
    3f -> stringResource(R.string.interval_3_hours)
    6f -> stringResource(R.string.interval_6_hours)
    8f -> stringResource(R.string.interval_8_hours)
    24f -> stringResource(R.string.interval_1_day)
    -1f -> stringResource(R.string.interval_never)
    else -> stringResource(R.string.interval_1_hour)
}

/**
 * 历史保留条数的显示名
 */
@Composable
fun keepCountLabel(count: Int): String = when (count) {
    100 -> stringResource(R.string.keep_count_100)
    200 -> stringResource(R.string.keep_count_200)
    500 -> stringResource(R.string.keep_count_500)
    1000 -> stringResource(R.string.keep_count_1000)
    0 -> stringResource(R.string.keep_count_forever)
    else -> stringResource(R.string.keep_count_500)
}

/**
 * 字体 id 的显示名
 *
 * 自定义字体的 id 是 "custom_N"，显示为文件名或「自定义字体」。
 */
@Composable
fun String.toFontLabel(): String = when (this) {
    "default" -> stringResource(R.string.font_default)
    "sans_serif" -> stringResource(R.string.font_sans_serif)
    "serif" -> stringResource(R.string.font_serif)
    "monospace" -> stringResource(R.string.font_monospace)
    else -> stringResource(R.string.font_custom)
}
