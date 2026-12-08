package com.jizhi.core.model

/**
 * 字体 id
 *
 * 持久化到 DataStore 的稳定标识 —— 改名会让已存的用户设置失效，
 * 所以只能追加新值，不能改已有值。
 *
 * id 与 [FontFamilyName] 一一对应：前者是「用户选的是哪一项」，
 * 后者是「这一项对应哪个系统字族」。
 */
object FontId {
    /** 系统默认（无衬线） */
    const val DEFAULT = "default"

    /** 无衬线 */
    const val SANS_SERIF = "sans_serif"

    /** 衬线 */
    const val SERIF = "serif"

    /** 等宽 */
    const val MONOSPACE = "monospace"

    /** 自定义字体 id 前缀，后接序号 */
    const val CUSTOM_PREFIX = "custom_"

    /** 默认选中的字体 id */
    const val DEFAULT_SELECTED = SERIF

    /** 自定义字体的 id */
    fun custom(index: Int): String = "$CUSTOM_PREFIX$index"

    /** 是否为自定义字体 */
    fun isCustom(id: String): Boolean = id.startsWith(CUSTOM_PREFIX)
}

/**
 * 系统字族名
 *
 * 取值即 Android 系统字族名，供 Compose 与 Glance 查表用。
 * 不要在业务代码里直接写这些字面量 —— 走 [FontFamilyName]。
 */
object FontFamilyName {
    /** 系统默认 */
    const val DEFAULT = "default"

    /** 无衬线 */
    const val SANS_SERIF = "sans-serif"

    /** 衬线 */
    const val SERIF = "serif"

    /** 等宽 */
    const val MONOSPACE = "monospace"
}
