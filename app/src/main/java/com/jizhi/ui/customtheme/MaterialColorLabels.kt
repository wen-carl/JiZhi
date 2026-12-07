package com.jizhi.ui.customtheme

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jizhi.R

/**
 * Material 基础色块的本地化名称
 *
 * 色盘上半部分是 48 个 Material 基础色块（12 色相 × 4 明度档）。
 * 光看颜色，48 块分不出谁是谁 —— 读屏用户只能听到「按钮」，
 * 无从挑选。所以给每块起个「红 · 淡」这样的名字。
 *
 * core:model 是纯 JVM 模块，只能带出序号（色相序号 / 明度档序号），
 * 名字在这里按当前语言拼。
 */
private val HUE_KEYS = listOf(
    R.string.color_hue_0,
    R.string.color_hue_1,
    R.string.color_hue_2,
    R.string.color_hue_3,
    R.string.color_hue_4,
    R.string.color_hue_5,
    R.string.color_hue_6,
    R.string.color_hue_7,
    R.string.color_hue_8,
    R.string.color_hue_9,
    R.string.color_hue_10,
    R.string.color_hue_11
)

private val LEVEL_KEYS = listOf(
    R.string.color_level_0,
    R.string.color_level_1,
    R.string.color_level_2,
    R.string.color_level_3
)

/**
 * 取 Material 基础色块的显示名，例如「红 · 淡」
 */
@Composable
fun materialColorName(hueIndex: Int, levelIndex: Int): String {
    val hue = HUE_KEYS.getOrNull(hueIndex)?.let { stringResource(it) } ?: hueIndex.toString()
    val level = LEVEL_KEYS.getOrNull(levelIndex)?.let { stringResource(it) } ?: levelIndex.toString()
    return stringResource(R.string.material_color_name, hue, level)
}
