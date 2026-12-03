package com.jizhi.core.model

/**
 * ColorScheme 角色
 *
 * 只列出实际用到的角色 —— Compose 的 ColorScheme 有 85 个角色，
 * 全部派生会徒增复杂度，未列出的走 Material 默认值。
 */
enum class ColorRole {
    PRIMARY,
    ON_PRIMARY,
    PRIMARY_CONTAINER,
    ON_PRIMARY_CONTAINER,
    INVERSE_PRIMARY,

    SECONDARY,
    ON_SECONDARY,
    SECONDARY_CONTAINER,
    ON_SECONDARY_CONTAINER,

    TERTIARY,
    ON_TERTIARY,
    TERTIARY_CONTAINER,
    ON_TERTIARY_CONTAINER,

    BACKGROUND,
    ON_BACKGROUND,
    SURFACE,
    ON_SURFACE,
    SURFACE_VARIANT,
    ON_SURFACE_VARIANT,
    SURFACE_TINT,
    SURFACE_BRIGHT,
    SURFACE_DIM,
    SURFACE_CONTAINER_LOWEST,
    SURFACE_CONTAINER_LOW,
    SURFACE_CONTAINER,
    SURFACE_CONTAINER_HIGH,
    SURFACE_CONTAINER_HIGHEST,

    INVERSE_SURFACE,
    INVERSE_ON_SURFACE,

    OUTLINE,
    OUTLINE_VARIANT,

    ERROR,
    ON_ERROR,
    ERROR_CONTAINER,
    ON_ERROR_CONTAINER,

    SCRIM
}

/**
 * 一套配色：角色 → ARGB
 */
data class PaletteColors(
    val colors: Map<ColorRole, Int>
) {
    /** 取角色色，不存在时返回 null */
    operator fun get(role: ColorRole): Int? = colors[role]

    /** 取角色色，不存在时抛异常 —— 用于「该角色必然存在」的场景 */
    fun require(role: ColorRole): Int = colors.getValue(role)

    fun with(role: ColorRole, color: Int): PaletteColors =
        PaletteColors(colors + (role to color))

    companion object {
        val EMPTY = PaletteColors(emptyMap())
    }
}
