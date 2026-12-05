package com.jizhi.core.model

/**
 * 亮暗模式
 */
enum class ThemeMode(val value: String) {
    /** 跟随系统的深浅设置 */
    SYSTEM("system"),

    /** 始终浅色 */
    LIGHT("light"),

    /** 始终深色 */
    DARK("dark");

    companion object {
        fun fromValue(value: String): ThemeMode =
            entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}
