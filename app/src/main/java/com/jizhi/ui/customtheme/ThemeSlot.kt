package com.jizhi.ui.customtheme

import com.jizhi.core.model.ThemeSeeds

/**
 * 自定义主题的四个槽位
 */
enum class ThemeSlot(val key: String) {
    PRIMARY("primary"),
    SECONDARY("secondary"),
    TERTIARY("tertiary"),
    BACKGROUND("background");

    companion object {
        fun fromKey(key: String): ThemeSlot =
            entries.firstOrNull { it.key == key } ?: PRIMARY
    }
}

/**
 * 取某个槽位在种子色集合中的值
 */
fun ThemeSeeds.colorOf(slot: ThemeSlot): Int = when (slot) {
    ThemeSlot.PRIMARY -> primary
    ThemeSlot.SECONDARY -> secondary
    ThemeSlot.TERTIARY -> tertiary
    ThemeSlot.BACKGROUND -> background
}

/**
 * 用某个槽位的新值构造新的种子色集合
 */
fun ThemeSeeds.withColor(slot: ThemeSlot, color: Int): ThemeSeeds = when (slot) {
    ThemeSlot.PRIMARY -> copy(primary = color)
    ThemeSlot.SECONDARY -> copy(secondary = color)
    ThemeSlot.TERTIARY -> copy(tertiary = color)
    ThemeSlot.BACKGROUND -> copy(background = color)
}
