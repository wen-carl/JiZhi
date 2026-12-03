package com.jizhi.core.model

/**
 * 配色主题标识
 *
 * [WALLPAPER] 为 Material You 动态取色，仅 Android 12+ 可用；
 * [CUSTOM] 使用用户自选的颜色。
 */
enum class PaletteId(val value: String, val displayName: String) {
    /** 跟随系统壁纸（Material You） */
    WALLPAPER("wallpaper", "跟随壁纸"),

    QINGHUA("qinghua", "青花瓷"),
    YANZHI("yanzhi", "胭脂"),
    ZHUANSHA("zhuansha", "朱砂"),
    ZHUQING("zhuqing", "竹青"),
    DUNHUANG("dunhuang", "敦煌"),
    QIUXIANG("qiuxiang", "秋香"),
    CUSTOM("custom", "自定义");

    /** 是否为用户自定义 */
    val isCustom: Boolean get() = this == CUSTOM

    /** 是否需要 Android 12+ 才能使用 */
    val requiresAndroid12: Boolean get() = this == WALLPAPER

    companion object {
        fun fromValue(value: String): PaletteId =
            entries.firstOrNull { it.value == value } ?: WALLPAPER
    }
}
