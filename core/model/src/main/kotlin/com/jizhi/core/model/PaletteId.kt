package com.jizhi.core.model

/**
 * 配色主题标识
 *
 * [WALLPAPER] 为 Material You 动态取色，仅 Android 12+ 可用；
 * [CUSTOM] 使用用户自选的颜色。
 */
enum class PaletteId(val value: String) {
    /** 跟随系统壁纸（Material You） */
    WALLPAPER("wallpaper"),

    QINGHUA("qinghua"),
    YANZHI("yanzhi"),
    ZHUANSHA("zhuansha"),
    ZHUQING("zhuqing"),
    DUNHUANG("dunhuang"),
    QIUXIANG("qiuxiang"),
    CUSTOM("custom");

    /** 是否为用户自定义 */
    val isCustom: Boolean get() = this == CUSTOM

    /** 是否需要 Android 12+ 才能使用 */
    val requiresAndroid12: Boolean get() = this == WALLPAPER

    companion object {
        fun fromValue(value: String): PaletteId =
            entries.firstOrNull { it.value == value } ?: WALLPAPER
    }
}
