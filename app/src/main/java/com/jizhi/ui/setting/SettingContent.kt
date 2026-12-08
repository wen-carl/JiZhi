package com.jizhi.ui.setting

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jizhi.LanguageConstants
import com.jizhi.R
import com.jizhi.core.model.BackgroundColorOption
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.PresetPalettes
import com.jizhi.core.model.ThemeMode
import com.jizhi.ui.components.AppCard
import com.jizhi.ui.components.GroupDivider
import com.jizhi.ui.components.SectionHeader
import com.jizhi.ui.components.SettingRow
import com.jizhi.ui.theme.Spacing
import com.jizhi.ui.theme.description
import com.jizhi.ui.theme.keepCountLabel
import com.jizhi.ui.theme.label
import com.jizhi.ui.theme.toFontLabel
import com.jizhi.ui.theme.updateIntervalLabel

/**
 * 设置页的正文结构
 *
 * 九个设置项打平为一页，分四组：
 * 外观与阅读 / 小组件 / 数据与语言 / 关于。
 *
 * 分组之间用 [SectionHeader] 隔开，组内的行装进一张 [AppCard] ——
 * 圆角只在组的外缘，组内用缩进的 [GroupDivider] 分行。
 *
 * 组内控件有两种形态：
 * - **内联**：亮暗模式、诗词换行、语言 —— 选项直接排在行里，少跳一次
 * - **弹层**：其余各项 —— 选中即关闭，值显示在行右侧
 */
@Composable
fun SettingContent(
    state: SettingState,
    onIntent: (SettingIntent) -> Unit,
    onNavigateToAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
    ) {
        item { SectionHeader(stringResource(R.string.setting_category_appearance)) }
        item { AppearanceGroup(state = state, onIntent = onIntent) }

        item { SectionHeader(stringResource(R.string.setting_category_widget)) }
        item { WidgetGroup(state = state, onIntent = onIntent) }

        item { SectionHeader(stringResource(R.string.setting_category_data)) }
        item { DataGroup(state = state, onIntent = onIntent) }

        item { SectionHeader(stringResource(R.string.setting_category_about)) }
        item {
            AboutGroup(
                versionName = state.versionName,
                onNavigateToAbout = onNavigateToAbout
            )
        }
    }
}

/** 外观与阅读：亮暗模式、配色主题、应用字体、诗词换行 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceGroup(state: SettingState, onIntent: (SettingIntent) -> Unit) {
    AppCard {
        SettingRow(
            title = stringResource(R.string.theme_mode),
            icon = Icons.Filled.Contrast,
            control = {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.themeMode == mode,
                            onClick = { onIntent(SettingIntent.UpdateThemeMode(mode)) },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)
                        ) {
                            // 标签不许折行 —— 折行会把这一段撑高，三段高度参差
                            Text(text = mode.label(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        )
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.theme_palette),
            subtitle = stringResource(R.string.setting_desc_theme_palette),
            icon = Icons.Filled.Palette,
            trailing = {
                ColorValue(
                    label = state.themePalette.label(),
                    color = paletteIdentityColor(state.themePalette)
                )
            },
            onClick = { onIntent(SettingIntent.ShowThemePaletteSheet) }
        )
        GroupDivider()
        FontSettingRow(state = state, onIntent = onIntent)
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.line_break_poem_display),
            icon = Icons.AutoMirrored.Filled.WrapText,
            control = {
                LineBreakRadioGroup(
                    selectedValue = state.selectedLineBreakMode,
                    onIntent = onIntent
                )
            }
        )
    }
}

/** 小组件：更新频率、背景色、文字色 */
@Composable
private fun WidgetGroup(state: SettingState, onIntent: (SettingIntent) -> Unit) {
    AppCard {
        SettingRow(
            title = stringResource(R.string.widget_update_interval),
            subtitle = stringResource(R.string.setting_desc_widget_interval),
            icon = Icons.Filled.Schedule,
            value = updateIntervalLabel(state.selectedInterval),
            onClick = { onIntent(SettingIntent.ShowIntervalSheet) }
        )
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.widget_background_color),
            icon = Icons.Filled.Wallpaper,
            trailing = {
                ColorValue(
                    label = BackgroundColorOption(state.backgroundColor).label(),
                    color = Color(state.backgroundColor)
                )
            },
            onClick = { onIntent(SettingIntent.ShowColorSheet) }
        )
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.widget_text_color),
            icon = Icons.Filled.FormatColorFill,
            trailing = {
                ColorValue(
                    label = BackgroundColorOption(state.textColor).label(),
                    color = Color(state.textColor)
                )
            },
            onClick = { onIntent(SettingIntent.ShowTextColorSheet) }
        )
    }
}

/** 数据与语言：历史记录保留条数、语言 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DataGroup(state: SettingState, onIntent: (SettingIntent) -> Unit) {
    AppCard {
        SettingRow(
            title = stringResource(R.string.history_keep_count),
            icon = Icons.Filled.History,
            value = keepCountLabel(state.historyKeepCount),
            onClick = { onIntent(SettingIntent.ShowKeepCountSheet) }
        )
        GroupDivider()
        SettingRow(
            title = stringResource(R.string.language_setting),
            icon = Icons.Filled.Language,
            control = {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    LanguageOptions.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = state.currentLanguage == option.value,
                            onClick = { onIntent(SettingIntent.SetLanguage(option.value)) },
                            shape = SegmentedButtonDefaults.itemShape(index, LanguageOptions.size)
                        ) {
                            // 标签不许折行 —— 折行会把这一段撑高，三段高度参差
                            Text(
                                text = stringResource(option.labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        )
    }
}

/** 关于：唯一会换页的行 */
@Composable
private fun AboutGroup(versionName: String, onNavigateToAbout: () -> Unit) {
    AppCard {
        SettingRow(
            title = stringResource(R.string.about_app_title),
            icon = Icons.Filled.Info,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(
                            R.string.setting_category_about_status,
                            versionName
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            onClick = onNavigateToAbout
        )
    }
}

/** 语言选项 —— 值与 LanguageConstants / LocaleManager 一致 */
private data class LanguageOption(val value: String, @StringRes val labelRes: Int)

private val LanguageOptions = listOf(
    LanguageOption(LanguageConstants.Language.SYSTEM.value, R.string.language_system),
    LanguageOption(LanguageConstants.Language.CHINESE.value, R.string.language_chinese),
    LanguageOption(LanguageConstants.Language.ENGLISH.value, R.string.language_english)
)

/**
 * 右侧的「当前值 + 色块」
 *
 * 值与色块同属一个尾部控件 —— [SettingRow] 的 `value` 与 `trailing` 二者只用其一，
 * 两个都占行的右侧，会挤掉标题。
 */
@Composable
private fun ColorValue(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(Spacing.sm))
        ColorSwatch(color)
    }
}

/** 24dp 圆形色块 */
@Composable
private fun ColorSwatch(color: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
    )
}

/**
 * 一套配色**代表色**
 *
 * 与配色选择器里的色块同源 —— 同一个「竹青」在设置行和选择器里必须是同一个颜色，
 * 否则用户会以为这是两套不同的色。
 *
 * 跟随壁纸（动态取色）与自定义配色没有固定色，退回当前生效的主色。
 */
@Composable
private fun paletteIdentityColor(palette: PaletteId): Color {
    val seeds = PresetPalettes.seedsOf(palette)
    return if (seeds != null) Color(seeds.primary) else MaterialTheme.colorScheme.primary
}

/**
 * 诗词换行的内联单选列表 —— 保留每个选项的说明文案
 *
 * 换行的三种方式差别全在说明里（看行宽 / 看标点 / 强制断句），
 * 只列标题的话用户无从判断，所以这一组不用分段按钮。
 */
@Composable
private fun LineBreakRadioGroup(selectedValue: Int, onIntent: (SettingIntent) -> Unit) {
    Column(Modifier.selectableGroup()) {
        LineBreakMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selectedValue == mode.value,
                        role = Role.RadioButton,
                        onClick = { onIntent(SettingIntent.UpdateLineBreakMode(mode.value)) }
                    )
                    .padding(vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selectedValue == mode.value, onClick = null)
                Spacer(Modifier.width(Spacing.sm))
                Column {
                    Text(mode.label(), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        mode.description(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * 「应用字体」行
 *
 * 直接用 [SettingRow]：标题本来就会跟着应用字体渲染 ——
 * `appTypography()` 已经把字体写进 `bodyLarge` 了，
 * 这一行此前手写一份结构，反而让当前值的位置与其它行不一致。
 */
@Composable
private fun FontSettingRow(state: SettingState, onIntent: (SettingIntent) -> Unit) {
    SettingRow(
        title = stringResource(R.string.app_font),
        subtitle = stringResource(R.string.setting_desc_app_font),
        icon = Icons.Filled.TextFields,
        value = state.selectedFontId.toFontLabel(),
        onClick = { onIntent(SettingIntent.ShowFontSheet) }
    )
}
