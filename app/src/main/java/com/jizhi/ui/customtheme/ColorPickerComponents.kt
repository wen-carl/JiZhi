package com.jizhi.ui.customtheme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jizhi.core.model.ColorPalette
import com.jizhi.core.model.ColorParser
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
        columns = GridCells.Fixed(8),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(ColorPalette.materialColors) { color ->
            ColorSwatch(color = color, selected = selected == color, onClick = { onSelect(color) })
        }

        items(ColorPalette.traditionalColors) { (name, color) ->
            ColorSwatch(
                color = color,
                selected = selected == color,
                onClick = { onSelect(color) },
                name = name
            )
        }
    }
}

/**
 * 单个色块
 */
@Composable
private fun ColorSwatch(
    color: Int,
    selected: Boolean,
    onClick: () -> Unit,
    name: String? = null
) {
    // 有名称的色块下方显示名称 —— 否则「胭脂」与「朱砂」无从分辨
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.aspectRatio(1f)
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
                .clickable(onClick = onClick)
                .semantics { contentDescription = name ?: "" }
        )
        if (name != null) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * HSV 取色器
 *
 * 色相环用 Canvas 绘制，明度与饱和度用滑块。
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

    // 以当前 HSL 合成预览色
    val preview = remember(hue, saturation, lightness) {
        ColorPalette.hslToArgb(hue.toDouble(), saturation, lightness)
    }

    // 明度滑块上的渐变条
    val lightnessGradient = remember(hue, saturation) {
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).map {
            Color(ColorPalette.hslToArgb(hue.toDouble(), saturation, it))
        }
    }

    val saturationGradient = remember(hue, lightness) {
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).map {
            Color(ColorPalette.hslToArgb(hue.toDouble(), it, lightness))
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Transparent)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = ColorParser.format(preview),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Slider(
            value = hue,
            onValueChange = {
                hue = it
                onColorChanged(ColorPalette.hslToArgb(hue.toDouble(), saturation, lightness))
            },
            valueRange = 0f..360f,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = Color(preview),
                activeTrackColor = Color(preview),
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )

        Slider(
            value = saturation,
            onValueChange = {
                saturation = it
                onColorChanged(ColorPalette.hslToArgb(hue.toDouble(), saturation, lightness))
            },
            valueRange = 0f..1f,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = Color(preview),
                activeTrackColor = Color(preview),
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )

        Slider(
            value = lightness,
            onValueChange = {
                lightness = it
                onColorChanged(ColorPalette.hslToArgb(hue.toDouble(), saturation, lightness))
            },
            valueRange = 0f..1f,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = Color(preview),
                activeTrackColor = Color(preview),
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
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

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "R",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.width(20.dp)
            )
            Slider(
                value = ((current shr 16) and 0xFF).toFloat(),
                onValueChange = {
                    val r: Int = it.roundToInt().coerceIn(0, 255)
                    val next: Int = (current and 0xFF00FFFF.toInt()) or (r shl 16)
                    hex = ColorParser.format(next)
                    error = false
                    onColorChanged(next)
                },
                valueRange = 0f..255f
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "G",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.width(20.dp)
            )
            Slider(
                value = ((current shr 8) and 0xFF).toFloat(),
                onValueChange = {
                    val g: Int = it.roundToInt().coerceIn(0, 255)
                    val next: Int = (current and 0xFFFF00FF.toInt()) or (g shl 8)
                    hex = ColorParser.format(next)
                    error = false
                    onColorChanged(next)
                },
                valueRange = 0f..255f
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "B",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.width(20.dp)
            )
            Slider(
                value = (current and 0xFF).toFloat(),
                onValueChange = {
                    val b: Int = it.roundToInt().coerceIn(0, 255)
                    val next: Int = (current and 0xFFFFFF00.toInt()) or b
                    hex = ColorParser.format(next)
                    error = false
                    onColorChanged(next)
                },
                valueRange = 0f..255f
            )
        }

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
