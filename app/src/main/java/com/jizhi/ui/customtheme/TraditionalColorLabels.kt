package com.jizhi.ui.customtheme

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jizhi.R

/**
 * 传统色名的本地化解析
 *
 * core:model 里存的是字符串资源 key（core:model 是纯 JVM 模块，
 * 无法引用 app 的 R.string）。
 */
private val TRADITIONAL_COLOR_KEYS: Map<String, Int> = mapOf(
        "tc_0" to R.string.tc_0,
        "tc_1" to R.string.tc_1,
        "tc_2" to R.string.tc_2,
        "tc_3" to R.string.tc_3,
        "tc_4" to R.string.tc_4,
        "tc_5" to R.string.tc_5,
        "tc_6" to R.string.tc_6,
        "tc_7" to R.string.tc_7,
        "tc_8" to R.string.tc_8,
        "tc_9" to R.string.tc_9,
        "tc_10" to R.string.tc_10,
        "tc_11" to R.string.tc_11,
        "tc_12" to R.string.tc_12,
        "tc_13" to R.string.tc_13,
        "tc_14" to R.string.tc_14,
        "tc_15" to R.string.tc_15,
        "tc_16" to R.string.tc_16,
        "tc_17" to R.string.tc_17,
        "tc_18" to R.string.tc_18,
        "tc_19" to R.string.tc_19,
        "tc_20" to R.string.tc_20,
        "tc_21" to R.string.tc_21,
        "tc_22" to R.string.tc_22,
        "tc_23" to R.string.tc_23,
        "tc_24" to R.string.tc_24,
        "tc_25" to R.string.tc_25,
        "tc_26" to R.string.tc_26,
        "tc_27" to R.string.tc_27,
        "tc_28" to R.string.tc_28,
        "tc_29" to R.string.tc_29,
        "tc_30" to R.string.tc_30,
        "tc_31" to R.string.tc_31,
        "tc_32" to R.string.tc_32,
        "tc_33" to R.string.tc_33,
        "tc_34" to R.string.tc_34,
)

/**
 * 取传统色的显示名
 *
 * 找不到对应资源时退回 key 本身。
 */
@Composable
fun traditionalColorName(key: String): String {
    val resId = TRADITIONAL_COLOR_KEYS[key] ?: return key
    return stringResource(resId)
}
