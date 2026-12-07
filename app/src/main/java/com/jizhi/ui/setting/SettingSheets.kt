package com.jizhi.ui.setting

import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jizhi.R
import com.jizhi.core.model.BackgroundColorOption
import com.jizhi.core.model.ColorParser
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.HistoryKeepCountOptions
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.PresetPalettes
import com.jizhi.core.model.UpdateIntervalOptions
import com.jizhi.core.model.WidgetColors
import com.jizhi.ui.components.SelectionSheet
import com.jizhi.ui.theme.Spacing
import com.jizhi.ui.theme.keepCountLabel
import com.jizhi.ui.theme.label
import com.jizhi.ui.theme.rememberAppFontFamily
import com.jizhi.ui.theme.updateIntervalLabel
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * 设置页的各类弹层
 *
 * 抽成独立函数有两个好处：主函数的行数与圈复杂度都降下来，
 * 而弹层之间的互斥关系（一次只会开一个）也更显眼。
 */
@Composable
internal fun SettingSheets(
    state: SettingState,
    onIntent: (SettingIntent) -> Unit,
    onNavigateToCustomTheme: () -> Unit
) {
    if (state.showThemePaletteSheet) {
        ThemePaletteBottomSheet(
            selected = state.themePalette,
            onSelected = { onIntent(SettingIntent.UpdateThemePalette(it)) },
            onCustomClick = onNavigateToCustomTheme,
            onDismiss = { onIntent(SettingIntent.HideThemePaletteSheet) }
        )
    }

    if (state.showIntervalSheet) {
        IntervalBottomSheet(
            selectedInterval = state.selectedInterval,
            onIntervalSelected = { onIntent(SettingIntent.UpdateInterval(it)) },
            onDismiss = { onIntent(SettingIntent.HideIntervalSheet) }
        )
    }

    if (state.showKeepCountSheet) {
        KeepCountBottomSheet(
            selectedCount = state.historyKeepCount,
            onCountSelected = { onIntent(SettingIntent.UpdateHistoryKeepCount(it)) },
            onDismiss = { onIntent(SettingIntent.HideKeepCountSheet) }
        )
    }

    if (state.showColorSheet) {
        ColorPickerBottomSheet(
            currentColor = state.backgroundColor,
            colorOptions = WidgetColors.BACKGROUND_COLORS,
            title = stringResource(R.string.select_background_color),
            onColorSelected = { onIntent(SettingIntent.UpdateBackgroundColor(it)) },
            onCustomClick = { onIntent(SettingIntent.ShowCustomColorDialog) },
            onDismiss = { onIntent(SettingIntent.HideColorSheet) }
        )
    }
}

/**
 * 颜色与字体相关的弹层
 *
 * 与 [SettingSheets] 分开是因为弹层太多，塞在一起函数会超长。
 */
@Composable
internal fun ColorAndFontSheets(
    state: SettingState,
    onIntent: (SettingIntent) -> Unit
) {
    if (state.showCustomColorDialog) {
        CustomColorDialog(
            title = stringResource(R.string.custom_color),
            initialColor = state.backgroundColor,
            onConfirm = { onIntent(SettingIntent.UpdateBackgroundColor(it)) },
            onDismiss = { onIntent(SettingIntent.HideCustomColorDialog) }
        )
    }

    if (state.showCustomTextColorDialog) {
        CustomColorDialog(
            title = stringResource(R.string.custom_color),
            initialColor = state.textColor,
            onConfirm = { onIntent(SettingIntent.UpdateTextColor(it)) },
            onDismiss = { onIntent(SettingIntent.HideCustomTextColorDialog) }
        )
    }

    if (state.showTextColorSheet) {
        ColorPickerBottomSheet(
            currentColor = state.textColor,
            colorOptions = WidgetColors.TEXT_COLORS,
            title = stringResource(R.string.select_color),
            onColorSelected = { onIntent(SettingIntent.UpdateTextColor(it)) },
            onCustomClick = { onIntent(SettingIntent.ShowCustomTextColorDialog) },
            onDismiss = { onIntent(SettingIntent.HideTextColorSheet) }
        )
    }

    if (state.showFontSheet) {
        FontPickerBottomSheet(
            currentFontId = state.selectedFontId,
            fontOptions = state.fontOptions,
            onFontSelected = { onIntent(SettingIntent.UpdateFont(it)) },
            onAddFontClick = { onIntent(SettingIntent.ShowAddFontDialog) },
            onDismiss = { onIntent(SettingIntent.HideFontSheet) }
        )
    }

    if (state.showAddFontDialog) {
        AddFontDialog(
            onDismiss = { onIntent(SettingIntent.HideAddFontDialog) },
            onFontAdded = { fontPath -> onIntent(SettingIntent.AddCustomFont(fontPath)) }
        )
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
    val swatchColors = rememberPaletteSwatchColors()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                // ModalBottomSheet 的内容容器不滚动 —— 选项一多（大字号下更甚），
                // 底部那行「以当前配色为基础自定义」会被测量成 0 高度而点不到
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.xl)
        ) {
            Text(
                text = stringResource(R.string.select_theme_palette),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
            )

            Column(Modifier.selectableGroup()) {
                PaletteId.entries.forEach { palette ->
                    val enabled = !palette.requiresAndroid12 || supportsDynamic
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected == palette,
                                enabled = enabled,
                                role = Role.RadioButton,
                                onClick = { onSelected(palette) }
                            )
                            .padding(horizontal = Spacing.lg, vertical = 12.dp)
                            .alpha(if (enabled) 1f else 0.38f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 色块槽位 —— 每行都占同样的位置，标签才会左右对齐
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            swatchColors[palette]?.let { PaletteSwatch(it) }
                        }
                        Spacer(Modifier.width(Spacing.md))
                        Column(Modifier.weight(1f)) {
                            Text(palette.label(), style = MaterialTheme.typography.bodyLarge)
                            // 「自定义」是选用，下面分隔线外还有一行「编辑」——
                            // 不加说明就会变成两个都叫「自定义」的入口
                            val subtitle = when {
                                !enabled -> stringResource(R.string.theme_requires_android12)
                                palette == PaletteId.CUSTOM -> stringResource(R.string.theme_palette_custom_desc)
                                else -> null
                            }
                            subtitle?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        RadioButton(selected = selected == palette, onClick = null)
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCustomClick() }
                    .padding(horizontal = Spacing.lg, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(Spacing.md))
                Text(
                    text = stringResource(R.string.theme_edit_custom),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

/**
 * 每套传统色的**代表色**（该套的种子主色）
 *
 * 配色选择器里给每套传统色配一个色块 —— 名字与颜色一起看才认得出是哪一套：
 * 胭脂与朱砂都是红，光看名字分不出，光看颜色也分不出。
 *
 * 用种子主色而不是 tonal 派生色：种子色就是这套传统色本身（胭脂 #9D2933、
 * 青花 #1E5AA8），tonal 在暗色下会变成一排淡色 pastel，认不出是哪套色。
 *
 * 跟随壁纸（动态取色）与自定义配色没有固定色，返回的映射里没有它们 ——
 * 那两行留空位，不给假色块。
 */
@Composable
private fun rememberPaletteSwatchColors(): Map<PaletteId, Color> {
    return remember {
        PaletteId.entries.mapNotNull { palette ->
            val seeds = PresetPalettes.seedsOf(palette) ?: return@mapNotNull null
            palette to Color(seeds.primary)
        }.toMap()
    }
}

/**
 * 配色色块 —— 24dp 圆形 + 1dp 描边
 *
 * 描边不是装饰：浅色块贴在浅底上，没有描边就看不出边界。
 */
@Composable
private fun PaletteSwatch(color: Color) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
    )
}

/** 更新频率 —— 通用单选面板 */
@Composable
private fun IntervalBottomSheet(
    selectedInterval: Float,
    onIntervalSelected: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val options = UpdateIntervalOptions.options
    SelectionSheet(
        title = stringResource(R.string.select_interval),
        options = options.map { updateIntervalLabel(it) },
        selectedIndex = options.indexOf(selectedInterval),
        onSelect = { onIntervalSelected(options[it]) },
        onDismiss = onDismiss
    )
}

/** 历史保留条数 —— 通用单选面板 */
@Composable
private fun KeepCountBottomSheet(
    selectedCount: Int,
    onCountSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = HistoryKeepCountOptions.options
    SelectionSheet(
        title = stringResource(R.string.select_keep_count),
        options = options.map { keepCountLabel(it) },
        selectedIndex = options.indexOf(selectedCount),
        onSelect = { onCountSelected(options[it]) },
        onDismiss = onDismiss
    )
}

/**
 * 颜色选择
 *
 * 色块用四列排开，最后一行留「自定义颜色」入口 ——
 * 预设里没有的颜色从那里进。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorPickerBottomSheet(
    currentColor: Int,
    colorOptions: List<BackgroundColorOption>,
    title: String,
    onColorSelected: (Int) -> Unit,
    onCustomClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                // 同上：内容容器不滚动，末行「自定义颜色」必须自己带滚动
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(vertical = Spacing.md)
            )

            // 整组包进 selectableGroup：读屏才会念成「一组单选，当前选了第几个」，
            // 否则每个色块都被念成独立的单选按钮。
            Column(Modifier.selectableGroup()) {
                colorOptions.chunked(4).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        rowColors.forEach { option ->
                            ColorOptionItem(
                                option = option,
                                isSelected = currentColor == option.color,
                                onClick = { onColorSelected(option.color) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - rowColors.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(Spacing.md))
                }

                CustomColorRow(
                    isSelected = currentColor !in colorOptions.map { it.color },
                    onClick = onCustomClick
                )
            }
        }
    }
}

/**
 * 「自定义颜色」那一行
 *
 * 它也是这一组单选里的一员 —— 当前用的颜色不在预设里时，它就是选中态。
 */
@Composable
private fun CustomColorRow(isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.custom_color),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = stringResource(R.string.color_picker_arag_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RadioButton(selected = isSelected, onClick = null)
    }
}

/**
 * 字体选择
 *
 * 每行都用**该字体本身**渲染一段样张 —— 光看字体名字，看不出差别。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FontPickerBottomSheet(
    currentFontId: String,
    fontOptions: List<FontOption>,
    onFontSelected: (String) -> Unit,
    onAddFontClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        FontSheetContent(
            currentFontId = currentFontId,
            fontOptions = fontOptions,
            onFontSelected = onFontSelected,
            onAddFontClick = onAddFontClick
        )
    }
}

/**
 * 字体面板的内容
 *
 * 与弹层外壳分开是为了能单独渲染它 —— 设置还没读回来时，
 * 列表是空的，这时要有提示文案，而不是一个空弹层。
 */
@Composable
internal fun FontSheetContent(
    currentFontId: String,
    fontOptions: List<FontOption>,
    onFontSelected: (String) -> Unit,
    onAddFontClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg)
            .padding(bottom = Spacing.xl)
    ) {
        Text(
            text = stringResource(R.string.select_font),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = Spacing.md)
        )

        if (fontOptions.isEmpty()) {
            Text(
                text = stringResource(R.string.select_font_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(Modifier.selectableGroup()) {
                fontOptions.forEach { fontOption ->
                    FontOptionRow(
                        fontOption = fontOption,
                        isSelected = currentFontId == fontOption.id,
                        onClick = { onFontSelected(fontOption.id) }
                    )
                }
            }
        }

        Spacer(Modifier.height(Spacing.md))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAddFontClick() }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.add_custom_font),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.add_font_file_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 一个字体选项
 *
 * 左边是**用该字体渲染的样张**，右边是字体名与文件名 ——
 * 文件名可能很长，截断成一行，不许把弹层撑破。
 */
@Composable
private fun FontOptionRow(
    fontOption: FontOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.font_sample_text),
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = rememberAppFontFamily(fontOption),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(
                text = fontOption.label(),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (fontOption.isCustom) {
                Text(
                    text = fontOption.fileName(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        RadioButton(selected = isSelected, onClick = null)
    }
}

/**
 * 自定义字体的文件名
 *
 * 存的是完整路径，只取文件名显示 —— 路径太长，弹层里放不下。
 */
private fun FontOption.fileName(): String =
    (fontPath ?: fontFamily).substringAfterLast('/')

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
                Spacer(modifier = Modifier.height(Spacing.sm))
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
        modifier = modifier.selectable(
            selected = isSelected,
            role = Role.RadioButton,
            onClick = onClick
        )
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(option.color))
                .then(
                    if (isSelected) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    }
                )
        )
        Spacer(modifier = Modifier.height(Spacing.xs))
        Text(
            text = option.label(),
            style = MaterialTheme.typography.bodySmall,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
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
        title = { Text(stringResource(R.string.add_custom_font_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.add_custom_font_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(Spacing.md))
                Text(
                    text = stringResource(R.string.custom_font_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { fontFilePicker.launch("font/*") }
            ) {
                Text(stringResource(R.string.select_font_file))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button))
            }
        }
    )
}

/**
 * 把用户选中的字体文件复制到应用私有目录
 *
 * 复制失败（文件被删、没有读权限……）一律当作「没选成」——
 * 对话框照常关掉，不打断用户。
 *
 * 三道防线：
 * - 输入流用 `use` 关闭 —— 复制中途抛异常时不留悬空 fd。
 * - 超过 [MAX_FONT_BYTES] 就中止 —— 文件选择器上的「字体」类型过滤只是建议，
 *   提供方可以给任意文件；没有上限的话一个几百 MB 的视频就能塞满应用存储。
 * - 校验文件头 —— 不是字体就当没选成，不去注册一个必然渲染失败的路径。
 */
private fun copyFontToPrivateDir(context: Context, uri: Uri): String? {
    var fontFile: File? = null
    var ok = false
    try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        inputStream.use { input ->
            val header = ByteArray(FONT_HEADER_SIZE)
            val read = readFully(input, header)
            val extension = fontExtension(header, read)
            if (extension == null) {
                Log.w("SettingSheets", "选中的文件不是字体，已忽略")
                return null
            }

            val file = context.getFileStreamPath("font_${System.currentTimeMillis()}.$extension")
            fontFile = file
            file.outputStream().use { output ->
                output.write(header, 0, read)
                copyWithLimit(input, output, MAX_FONT_BYTES - read)
            }
        }
        ok = true
        return fontFile?.absolutePath
    } catch (e: IOException) {
        // 复制失败（文件被删、没有读权限……）一律当作「没选成」——
        // 对话框照常关掉，不打断用户。但要留一笔日志：
        // 否则用户只看到「什么都没发生」，无从判断是自己选错了文件还是应用的问题。
        Log.w("SettingSheets", "复制字体文件失败：${e.message}", e)
        return null
    } catch (e: SecurityException) {
        Log.w("SettingSheets", "复制字体文件失败（无权限）：${e.message}", e)
        return null
    } finally {
        // 失败时别把半截文件留在应用私有目录里
        if (!ok) fontFile?.delete()
    }
}

/** 字体文件的大小上限 —— 常见中文字体也就十几 MB，再大就不像字体了 */
private const val MAX_FONT_BYTES = 32L * 1024 * 1024

/** 字体文件头要读几个字节 */
private const val FONT_HEADER_SIZE = 4

/**
 * 读满 [buffer]，返回实际读到的字节数
 *
 * 读到 0 字节说明流已到底或读失败 —— 交给调用方判是不是字体。
 */
private fun readFully(input: InputStream, buffer: ByteArray): Int {
    var total = 0
    while (total < buffer.size) {
        val read = input.read(buffer, total, buffer.size - total)
        if (read <= 0) break
        total += read
    }
    return total
}

/**
 * 是不是字体文件头 —— 是的话给出扩展名，不是的话返回 null
 *
 * TTF: `00 01 00 00`；OTF: `OTTO`；TTC: `ttcf`；旧版 TTF: `true`。
 */
private fun fontExtension(header: ByteArray, size: Int): String? {
    if (size < FONT_HEADER_SIZE) return null
    val magic = header.take(FONT_HEADER_SIZE).map { it.toInt() and 0xFF }
    return when (magic) {
        listOf(0x00, 0x01, 0x00, 0x00) -> "ttf"
        listOf(0x74, 0x72, 0x75, 0x65) -> "ttf"
        listOf(0x4F, 0x54, 0x54, 0x4F) -> "otf"
        listOf(0x74, 0x74, 0x63, 0x66) -> "ttc"
        else -> null
    }
}

/**
 * 带上限的复制
 *
 * 超过 [limit] 字节就抛 [IOException] 中止 —— 不能等复制完了再判断，
 * 那时应用存储已经被填满了。
 */
private fun copyWithLimit(input: InputStream, output: OutputStream, limit: Long) {
    val buffer = ByteArray(8 * 1024)
    var total = 0L
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        total += read
        if (total > limit) throw IOException("文件超过 ${limit / 1024 / 1024} MB 上限")
        output.write(buffer, 0, read)
    }
}
