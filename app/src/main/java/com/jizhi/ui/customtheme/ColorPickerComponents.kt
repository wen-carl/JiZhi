package com.jizhi.ui.customtheme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jizhi.R
import com.jizhi.core.model.ColorPalette
import com.jizhi.core.model.ColorParser
import com.jizhi.ui.theme.AppShapes
import com.jizhi.ui.theme.Spacing
import kotlin.math.roundToInt

/**
 * 色盘网格
 *
 * 上半部分是 Material 基础色相（48 色），下半部分是中国传统色（带名称）。
 */
@Composable
fun ColorGrid(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        // 自适应列宽：固定 8 列时每格仅约 45dp，英文名（Ultramarine、Sandalwood）
        // 会被硬拆到两行。Adaptive 让每格至少 52dp，名字可完整显示。
        columns = GridCells.Adaptive(minSize = 52.dp),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        items(ColorPalette.materialSwatches) { swatch ->
            ColorSwatch(
                color = swatch.color,
                selected = selected == swatch.color,
                onClick = { onSelect(swatch.color) },
                accessibilityLabel = materialColorName(swatch.hueIndex, swatch.levelIndex)
            )
        }

        items(ColorPalette.traditionalColors) { (nameKey, color) ->
            ColorSwatch(
                color = color,
                selected = selected == color,
                onClick = { onSelect(color) },
                name = traditionalColorName(nameKey)
            )
        }
    }
}

/**
 * 单个色块
 *
 * @param name 可见的名称（只有传统色有）—— 显示在色块下方
 * @param accessibilityLabel 读屏名称。Material 基础色没有可见名称
 *        （48 个色块各写一行字会把色盘撑爆），但读屏必须有名字，
 *        否则用户只能听到「按钮」。
 */
@Composable
private fun ColorSwatch(
    color: Int,
    selected: Boolean,
    onClick: () -> Unit,
    name: String? = null,
    accessibilityLabel: String? = null
) {
    // 有名称的色块下方显示名称 —— 否则「胭脂」与「朱砂」无从分辨
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .aspectRatio(1f)
            // 点击区放在整格上（≈52dp）而不是色块本身（≈32dp 高）：
            // 触摸目标够大，读屏也能把它当作一个整体来念。
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            // 把下方的名称文本并进来 —— 否则读屏会先念一个无名按钮，
            // 再单独念一遍名称，信息被拆成两段。
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityLabel ?: name ?: ""
            }
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Color(color))
                .then(
                    if (selected) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    } else {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    }
                )
        )
        if (name != null) {
            // 8 列网格的色块较窄，英文名（如 Ultramarine / Sandalwood）
            // 单行会被裁掉，故缩小字号并允许折行
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 8.sp,
                lineHeight = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Visible,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * HSV 取色器
 *
 * 三个滑块：色相 / 饱和度 / 明度。
 * 轨道用真实渐变 —— 色相是彩虹，饱和度由当前色渐变到灰，明度由黑经当前色到白。
 */
@Composable
fun HsvPicker(
    initial: Int,
    onColorChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val (initialHue, initialSat, initialLight) = remember(initial) {
        ColorPalette.argbToHsl(initial)
    }

    var hue by remember(initial) { mutableStateOf(initialHue.toFloat()) }
    var saturation by remember(initial) { mutableStateOf(initialSat) }
    var lightness by remember(initial) { mutableStateOf(initialLight) }

    val preview = remember(hue, saturation, lightness) {
        ColorPalette.hslToArgb(hue.toDouble(), saturation, lightness)
    }

    // 色相轨道：彩虹
    val hueGradient: List<Color> = remember {
        (0..360 step 30).map { Color(ColorPalette.hslToArgb(it.toDouble(), 1f, 0.5f)) }
    }
    // 饱和度轨道：当前色 → 灰
    val saturationGradient: List<Color> = remember(hue, lightness) {
        listOf(1f, 0.5f, 0f).map {
            Color(ColorPalette.hslToArgb(hue.toDouble(), it, lightness))
        }
    }
    // 明度轨道：黑 → 当前色 → 白
    val lightnessGradient: List<Color> = remember(hue, saturation) {
        listOf(0f, 0.5f, 1f).map {
            Color(ColorPalette.hslToArgb(hue.toDouble(), saturation, it))
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(AppShapes.control)
                .background(Color.Transparent)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppShapes.control),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ColorParser.format(preview),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        SliderRow(
            label = stringResource(R.string.picker_hue),
            value = hue,
            valueRange = 0f..360f,
            gradient = hueGradient,
            onValueChange = {
                hue = it
                onColorChanged(ColorPalette.hslToArgb(hue.toDouble(), saturation, lightness))
            }
        )

        SliderRow(
            label = stringResource(R.string.picker_saturation),
            value = saturation,
            valueRange = 0f..1f,
            gradient = saturationGradient,
            onValueChange = {
                saturation = it
                onColorChanged(ColorPalette.hslToArgb(hue.toDouble(), saturation, lightness))
            }
        )

        SliderRow(
            label = stringResource(R.string.picker_lightness),
            value = lightness,
            valueRange = 0f..1f,
            gradient = lightnessGradient,
            onValueChange = {
                lightness = it
                onColorChanged(ColorPalette.hslToArgb(hue.toDouble(), saturation, lightness))
            }
        )
    }
}

/**
 * 带标签与渐变轨道的滑块
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    gradient: List<Color>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Material3 1.5 起 Slider 改为状态式 API —— 值由 SliderState 持有，
        // 外部通过 onValueChange 回传。
        val sliderState = rememberSliderState(value = value, trackRange = valueRange)
        LaunchedEffect(value) {
            // 外部值变化时同步回滑块（拖动过程中二者本就一致，这里是兜底）
            if (sliderState.value != value) sliderState.value = value
        }
        Slider(
            state = sliderState,
            onValueChange = onValueChange,
            track = { trackState ->
                SliderDefaults.Track(
                    sliderState = trackState,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier.drawBehind {
                        drawGradientTrack(gradient)
                    }
                )
            },
        )
    }
}

/**
 * 在轨道上绘制渐变
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGradientTrack(
    colors: List<Color>
) {
    if (colors.isEmpty()) return
    val step = size.width / colors.size
    colors.forEachIndexed { index, color ->
        drawRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(step * index, 0f),
            size = androidx.compose.ui.geometry.Size(step + 1f, size.height)
        )
    }
}

/**
 * RGB 滑块 + 十六进制输入
 *
 * 两者双向同步。
 */
@Composable
fun RgbEditor(
    initial: Int,
    onColorChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var hex by remember(initial) { mutableStateOf(ColorParser.format(initial)) }
    var error by remember { mutableStateOf(false) }

    val current: Int = ColorParser.parse(hex) ?: initial

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = ColorParser.format(current),
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace
        )

        Spacer(modifier = Modifier.height(Spacing.sm))

        // 每条通道用「黑 → 纯色」渐变，符合常见取色器习惯
        ChannelSlider(
            channel = "R",
            value = ((current shr 16) and 0xFF).toFloat(),
            gradient = listOf(Color.Black, Color.Red),
            onValueChange = { v ->
                val r: Int = v.roundToInt().coerceIn(0, 255)
                val next: Int = (current and 0xFF00FFFF.toInt()) or (r shl 16)
                hex = ColorParser.format(next)
                error = false
                onColorChanged(next)
            }
        )

        ChannelSlider(
            channel = "G",
            value = ((current shr 8) and 0xFF).toFloat(),
            gradient = listOf(Color.Black, Color.Green),
            onValueChange = { v ->
                val g: Int = v.roundToInt().coerceIn(0, 255)
                val next: Int = (current and 0xFFFF00FF.toInt()) or (g shl 8)
                hex = ColorParser.format(next)
                error = false
                onColorChanged(next)
            }
        )

        ChannelSlider(
            channel = "B",
            value = (current and 0xFF).toFloat(),
            gradient = listOf(Color.Black, Color.Blue),
            onValueChange = { v ->
                val b: Int = v.roundToInt().coerceIn(0, 255)
                val next: Int = (current and 0xFFFFFF00.toInt()) or b
                hex = ColorParser.format(next)
                error = false
                onColorChanged(next)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        HexInput(
            value = hex,
            isError = error,
            onValueChange = { newText ->
                hex = newText
                val parsed = ColorParser.parse(newText)
                if (parsed != null) {
                    error = false
                    onColorChanged(parsed)
                } else {
                    error = true
                }
            }
        )
    }
}

/**
 * 单个颜色通道的滑块
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ChannelSlider(
    channel: String,
    value: Float,
    gradient: List<Color>,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = channel,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(20.dp)
        )
        // Material3 1.5 起 Slider 改为状态式 API
        val sliderState = rememberSliderState(value = value, trackRange = 0f..255f)
        LaunchedEffect(value) {
            if (sliderState.value != value) sliderState.value = value
        }
        Slider(
            state = sliderState,
            onValueChange = onValueChange,
            track = { trackState ->
                SliderDefaults.Track(
                    sliderState = trackState,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier.drawBehind {
                        drawGradientTrack(gradient)
                    }
                )
            }
        )
    }
}
