package com.jizhi.ui.setting

import android.content.Context
import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.LanguageConstants
import com.jizhi.LocaleManager
import com.jizhi.R
import com.jizhi.ui.findActivity
import com.jizhi.core.model.ThemeMode
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ColorParser
import com.jizhi.core.model.BackgroundColorOption
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.LineBreakModeOptions
import com.jizhi.core.model.UpdateIntervalOptions
import com.jizhi.core.model.WidgetColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.jizhi.core.model.HistoryKeepCountOptions
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(
    viewModel: SettingViewModel,
    onNavigateBack: () -> Unit = {},
    onNavigateToCustomTheme: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.processIntent(SettingIntent.LoadSettings)
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { effect ->
            when (effect) {
                is SettingSideEffect.NavigateBack -> onNavigateBack()
                is SettingSideEffect.RefreshWidget -> {}
                is SettingSideEffect.RecreateActivity -> context.findActivity()?.recreate()
            }
        }
    }

    val currentLanguage by LocaleManager.currentLanguage.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                navigationIcon = {
                    IconButton(onClick = { viewModel.processIntent(SettingIntent.NavigateBack) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_description_back_alt)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            item {
                SettingSectionTitle(stringResource(R.string.appearance))
            }

            item {
                SettingItem(
                    title = stringResource(R.string.theme_mode),
                    value = state.themeMode.displayName,
                    onClick = { viewModel.processIntent(SettingIntent.ShowThemeModeSheet) }
                )
            }

            item {
                SettingItem(
                    title = stringResource(R.string.theme_palette),
                    value = state.themePalette.displayName,
                    onClick = { viewModel.processIntent(SettingIntent.ShowThemePaletteSheet) }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                LanguageSettingItem(
                    currentLanguage = currentLanguage,
                    // 走 ViewModel 才能发出 RecreateActivity ——
                    // 直接调 LocaleManager.setLanguage 会让界面等到切后台才刷新
                    onLanguageSelected = { language ->
                        viewModel.processIntent(SettingIntent.SetLanguage(language))
                    }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                SettingItem(
                    title = stringResource(R.string.widget_update_interval),
                    value = getIntervalDisplayText(state.selectedInterval),
                    onClick = { viewModel.processIntent(SettingIntent.ShowIntervalSheet) }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                SettingItem(
                    title = stringResource(R.string.history_keep_count),
                    value = getKeepCountDisplayText(state.historyKeepCount),
                    onClick = { viewModel.processIntent(SettingIntent.ShowKeepCountSheet) }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                SettingItem(
                    title = stringResource(R.string.line_break_poem_display),
                    value = LineBreakModeOptions.options.find { it.first == state.selectedLineBreakMode }?.second
                        ?: "",
                    onClick = { viewModel.processIntent(SettingIntent.ShowLineBreakSheet) }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                SettingItemWithFontPreview(
                    title = stringResource(R.string.app_font),
                    value = state.selectedFontName,
                    onClick = { viewModel.processIntent(SettingIntent.ShowFontSheet) }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                SettingItemWithPreview(
                    title = stringResource(R.string.widget_background_color),
                    value = state.selectedColorName,
                    color = state.backgroundColor,
                    onClick = { viewModel.processIntent(SettingIntent.ShowColorSheet) }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item {
                SettingItemWithPreview(
                    title = stringResource(R.string.widget_text_color),
                    value = state.selectedTextColorName,
                    color = state.textColor,
                    onClick = { viewModel.processIntent(SettingIntent.ShowTextColorSheet) }
                )
            }
        }
    }

    if (state.showThemeModeSheet) {
        ThemeModeBottomSheet(
            selected = state.themeMode,
            onSelected = { viewModel.processIntent(SettingIntent.UpdateThemeMode(it)) },
            onDismiss = { viewModel.processIntent(SettingIntent.HideThemeModeSheet) }
        )
    }

    if (state.showThemePaletteSheet) {
        ThemePaletteBottomSheet(
            selected = state.themePalette,
            onSelected = { viewModel.processIntent(SettingIntent.UpdateThemePalette(it)) },
            onCustomClick = { onNavigateToCustomTheme() },
            onDismiss = { viewModel.processIntent(SettingIntent.HideThemePaletteSheet) }
        )
    }

    if (state.showIntervalSheet) {
        IntervalBottomSheet(
            selectedInterval = state.selectedInterval,
            onIntervalSelected = { viewModel.processIntent(SettingIntent.UpdateInterval(it)) },
            onDismiss = { viewModel.processIntent(SettingIntent.HideIntervalSheet) }
        )
    }

    if (state.showKeepCountSheet) {
        KeepCountBottomSheet(
            selectedCount = state.historyKeepCount,
            onCountSelected = { viewModel.processIntent(SettingIntent.UpdateHistoryKeepCount(it)) },
            onDismiss = { viewModel.processIntent(SettingIntent.HideKeepCountSheet) }
        )
    }

    if (state.showLineBreakSheet) {
        LineBreakBottomSheet(
            selectedMode = state.selectedLineBreakMode,
            onModeSelected = { viewModel.processIntent(SettingIntent.UpdateLineBreakMode(it)) },
            onDismiss = { viewModel.processIntent(SettingIntent.HideLineBreakSheet) }
        )
    }

    if (state.showColorSheet) {
        ColorPickerBottomSheet(
            currentColor = state.backgroundColor,
            currentColorName = state.selectedColorName,
            colorOptions = WidgetColors.BACKGROUND_COLORS,
            title = stringResource(R.string.select_background_color),
            onColorSelected = { color, name ->
                viewModel.processIntent(
                    SettingIntent.UpdateBackgroundColor(
                        color,
                        name
                    )
                )
            },
            onCustomClick = { viewModel.processIntent(SettingIntent.ShowCustomColorDialog) },
            onDismiss = { viewModel.processIntent(SettingIntent.HideColorSheet) }
        )
    }

    if (state.showCustomColorDialog) {
        CustomColorDialog(
            title = stringResource(R.string.custom_color),
            initialColor = state.backgroundColor,
            onConfirm = { color ->
                viewModel.processIntent(SettingIntent.UpdateBackgroundColor(color, "自定义"))
            },
            onDismiss = { viewModel.processIntent(SettingIntent.HideCustomColorDialog) }
        )
    }

    if (state.showCustomTextColorDialog) {
        CustomColorDialog(
            title = stringResource(R.string.custom_color),
            initialColor = state.textColor,
            onConfirm = { color ->
                viewModel.processIntent(SettingIntent.UpdateTextColor(color, "自定义"))
            },
            onDismiss = { viewModel.processIntent(SettingIntent.HideCustomTextColorDialog) }
        )
    }

    if (state.showTextColorSheet) {
        ColorPickerBottomSheet(
            currentColor = state.textColor,
            currentColorName = state.selectedTextColorName,
            colorOptions = WidgetColors.TEXT_COLORS,
            title = stringResource(R.string.select_color),
            onColorSelected = { color, name ->
                viewModel.processIntent(
                    SettingIntent.UpdateTextColor(
                        color,
                        name
                    )
                )
            },
            onCustomClick = { viewModel.processIntent(SettingIntent.ShowCustomTextColorDialog) },
            onDismiss = { viewModel.processIntent(SettingIntent.HideTextColorSheet) }
        )
    }

    if (state.showFontSheet) {
        FontPickerBottomSheet(
            currentFontId = state.selectedFontId,
            currentFontName = state.selectedFontName,
            fontOptions = state.fontOptions,
            onFontSelected = { fontId, fontName ->
                viewModel.processIntent(
                    SettingIntent.UpdateFont(
                        fontId,
                        fontName
                    )
                )
            },
            onAddFontClick = { viewModel.processIntent(SettingIntent.ShowAddFontDialog) },
            onDismiss = { viewModel.processIntent(SettingIntent.HideFontSheet) }
        )
    }

    if (state.showAddFontDialog) {
        AddFontDialog(
            onDismiss = { viewModel.processIntent(SettingIntent.HideAddFontDialog) },
            onFontAdded = { fontPath -> viewModel.processIntent(SettingIntent.AddCustomFont(fontPath)) }
        )
    }
}

/**
 * 分组标题
 */
@Composable
private fun SettingSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

/**
 * 亮暗模式选择
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeModeBottomSheet(
    selected: ThemeMode,
    onSelected: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            Text(
                text = stringResource(R.string.select_theme_mode),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )

            ThemeMode.entries.forEach { mode ->
                ListItem(
                    headlineContent = { Text(mode.displayName) },
                    trailingContent = {
                        if (selected == mode) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.widget_selected),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier.clickable { onSelected(mode) }
                )
            }
        }
    }
}

/**
 * 配色主题选择
 *
 * 「跟随壁纸」在 Android 12 以下置灰 —— Material You 动态取色依赖 API 31。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemePaletteBottomSheet(
    selected: PaletteId,
    onSelected: (PaletteId) -> Unit,
    onCustomClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            Text(
                text = stringResource(R.string.select_theme_palette),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )

            PaletteId.entries.forEach { palette ->
                val enabled = !palette.requiresAndroid12 || supportsDynamic
                ListItem(
                    headlineContent = { Text(palette.displayName) },
                    supportingContent = if (palette.requiresAndroid12 && !supportsDynamic) {
                        { Text(stringResource(R.string.theme_requires_android12)) }
                    } else {
                        null
                    },
                    trailingContent = {
                        if (selected == palette) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.widget_selected),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier
                        .clickable(enabled = enabled) { onSelected(palette) }
                        .alpha(if (enabled) 1f else 0.38f)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            ListItem(
                headlineContent = { Text(stringResource(R.string.theme_edit_custom)) },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                modifier = Modifier.clickable { onCustomClick() }
            )
        }
    }
}

@Composable
private fun SettingItem(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(value) },
        trailingContent = {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SettingItemWithPreview(
    title: String,
    value: String,
    color: Int,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(value) },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(androidx.compose.ui.graphics.Color(color))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SettingItemWithFontPreview(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(value) },
        trailingContent = {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IntervalBottomSheet(
    selectedInterval: Float,
    onIntervalSelected: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            Text(
                text = stringResource(R.string.select_interval),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )

            UpdateIntervalOptions.options.forEachIndexed { index, (hours, displayText) ->
                Column {
                    ListItem(
                        headlineContent = { Text(displayText) },
                        trailingContent = {
                            if (selectedInterval == hours) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.widget_selected),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.clickable { onIntervalSelected(hours) }
                    )
                    if (index < UpdateIntervalOptions.options.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KeepCountBottomSheet(
    selectedCount: Int,
    onCountSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            Text(
                text = stringResource(R.string.select_keep_count),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )

            HistoryKeepCountOptions.options.forEachIndexed { index, (count, displayText) ->
                Column {
                    ListItem(
                        headlineContent = { Text(displayText) },
                        trailingContent = {
                            if (selectedCount == count) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.widget_selected),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.clickable { onCountSelected(count) }
                    )
                    if (index < HistoryKeepCountOptions.options.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LineBreakBottomSheet(
    selectedMode: Int,
    onModeSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            Text(
                text = stringResource(R.string.select_line_break),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )

            LineBreakModeOptions.options.forEachIndexed { index, (value, displayName) ->
                Column {
                    ListItem(
                        headlineContent = { Text(displayName) },
                        supportingContent = {
                            Text(
                                text = LineBreakModeOptions.descriptions[value] ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingContent = {
                            if (selectedMode == value) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.widget_selected),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.clickable { onModeSelected(value) }
                    )
                    if (index < LineBreakModeOptions.options.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorPickerBottomSheet(
    currentColor: Int,
    currentColorName: String,
    colorOptions: List<BackgroundColorOption>,
    title: String,
    onColorSelected: (Int, String) -> Unit,
    onCustomClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(24.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val chunks = colorOptions.chunked(4)
                items(chunks) { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowColors.forEach { option ->
                            ColorOptionItem(
                                option = option,
                                isSelected = currentColor == option.color,
                                onClick = { onColorSelected(option.color, option.name) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - rowColors.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            ListItem(
                headlineContent = { Text(stringResource(R.string.custom_color)) },
                supportingContent = { Text("输入ARGB格式颜色值") },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingContent = {
                    if (currentColorName == "自定义") {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.widget_selected),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                modifier = Modifier.clickable(onClick = onCustomClick)
            )
        }
    }
}

/**
 * 自定义颜色对话框
 *
 * 供「自定义」入口使用 —— 输入 ARGB 颜色值。
 */
@Composable
private fun CustomColorDialog(
    title: String,
    initialColor: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(ColorParser.format(initialColor)) }
    var hasError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.custom_color_hint_full),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        hasError = false
                    },
                    label = { Text(stringResource(R.string.color_value)) },
                    singleLine = true,
                    isError = hasError,
                    supportingText = {
                        if (hasError) {
                            Text(
                                text = stringResource(R.string.color_format_error),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = ColorParser.parse(input)
                    if (parsed == null) {
                        hasError = true
                    } else {
                        onConfirm(parsed)
                    }
                }
            ) {
                Text(stringResource(R.string.confirm_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button))
            }
        }
    )
}

@Composable
private fun ColorOptionItem(
    option: BackgroundColorOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(androidx.compose.ui.graphics.Color(option.color))
                .then(
                    if (isSelected) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    }
                )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = option.name,
            style = MaterialTheme.typography.bodySmall,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FontPickerBottomSheet(
    currentFontId: String,
    currentFontName: String,
    fontOptions: List<FontOption>,
    onFontSelected: (String, String) -> Unit,
    onAddFontClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(R.string.select_font),
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(24.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(fontOptions) { fontOption ->
                    ListItem(
                        headlineContent = { Text(fontOption.name) },
                        supportingContent = {
                            if (fontOption.isCustom) {
                                Text(
                                    text = fontOption.fontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        leadingContent = {
                            if (fontOption.isCustom) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        trailingContent = {
                            if (currentFontId == fontOption.id) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.widget_selected),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.clickable {
                            onFontSelected(
                                fontOption.id,
                                fontOption.name
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ListItem(
                headlineContent = { Text(stringResource(R.string.add_custom_font)) },
                supportingContent = { Text("从文件选择 .ttf 或 .otf 字体文件") },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                modifier = Modifier.clickable(onClick = onAddFontClick)
            )
        }
    }
}

@Composable
private fun AddFontDialog(
    onDismiss: () -> Unit,
    onFontAdded: (String) -> Unit
) {
    val context = LocalContext.current
    val fontFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val fontPath = copyFontToPrivateDir(context, it)
            if (fontPath != null) {
                onFontAdded(fontPath)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加自定义字体") },
        text = {
            Column {
                Text(
                    text = "选择字体文件（.ttf 或 .otf 格式）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "提示：自定义字体会应用到整个应用，包括首页、详情页、历史记录和小组件。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { fontFilePicker.launch("font/*") }
            ) {
                Text("选择文件")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSettingItem(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit
) {
    var showLanguageSheet by remember { mutableStateOf(false) }

    ListItem(
        headlineContent = { Text(stringResource(R.string.language_setting)) },
        supportingContent = {
            Text(
                when (currentLanguage) {
                    "chinese" -> stringResource(R.string.language_chinese)
                    "english" -> stringResource(R.string.language_english)
                    else -> stringResource(R.string.language_system)
                }
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        modifier = Modifier.clickable { showLanguageSheet = true }
    )

    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = stringResource(R.string.language_select),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(vertical = 16.dp)
                )

                LanguageOptionItem(
                    title = stringResource(R.string.language_system),
                    isSelected = currentLanguage == "system",
                    onClick = {
                        showLanguageSheet = false
                        onLanguageSelected(LanguageConstants.Language.SYSTEM.value)
                    }
                )

                LanguageOptionItem(
                    title = stringResource(R.string.language_chinese),
                    isSelected = currentLanguage == "chinese",
                    onClick = {
                        showLanguageSheet = false
                        onLanguageSelected(LanguageConstants.Language.CHINESE.value)
                    }
                )

                LanguageOptionItem(
                    title = stringResource(R.string.language_english),
                    isSelected = currentLanguage == "english",
                    onClick = {
                        showLanguageSheet = false
                        onLanguageSelected(LanguageConstants.Language.ENGLISH.value)
                    }
                )
            }
        }
    }
}

@Composable
private fun LanguageOptionItem(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        trailingContent = {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

private fun copyFontToPrivateDir(context: Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val fileName = "font_${System.currentTimeMillis()}.ttf"
        val fontFile = context.getFileStreamPath(fileName)

        fontFile.outputStream().use { output ->
            inputStream.copyTo(output)
        }
        inputStream.close()

        fontFile.absolutePath
    } catch (e: Exception) {
        null
    }
}

private fun getIntervalDisplayText(intervalHours: Float): String {
    return when (intervalHours) {
        0.25f -> "15分钟"
        0.5f -> "30分钟"
        1f -> "1小时"
        2f -> "2小时"
        3f -> "3小时"
        6f -> "6小时"
        8f -> "8小时"
        24f -> "1天"
        -1f -> "永不自动更新"
        else -> "1小时"
    }
}

private fun getKeepCountDisplayText(keepCount: Int): String =
    HistoryKeepCountOptions.options
        .firstOrNull { it.first == keepCount }
        ?.second
        ?: "保留最近 $keepCount 条"
