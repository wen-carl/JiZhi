package com.jizhi.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.jizhi.core.model.ColorRole
import com.jizhi.core.model.PaletteColors

/**
 * 把 [PaletteColors] 组装成 Compose 的 [ColorScheme]
 *
 * 未派生的角色走 Material 默认值（Compose 侧补齐）。
 */
object ColorSchemeMapper {

    /**
     * @param palette 派生出的角色色
     * @param dark 是否为暗色
     */
    fun toColorScheme(palette: PaletteColors, dark: Boolean): ColorScheme {
        val base = if (dark) darkColorScheme() else lightColorScheme()

        return base.copy(
            primary = palette[ColorRole.PRIMARY]?.toColor() ?: base.primary,
            onPrimary = palette[ColorRole.ON_PRIMARY]?.toColor() ?: base.onPrimary,
            primaryContainer = palette[ColorRole.PRIMARY_CONTAINER]?.toColor()
                ?: base.primaryContainer,
            onPrimaryContainer = palette[ColorRole.ON_PRIMARY_CONTAINER]?.toColor()
                ?: base.onPrimaryContainer,
            inversePrimary = palette[ColorRole.INVERSE_PRIMARY]?.toColor()
                ?: base.inversePrimary,

            secondary = palette[ColorRole.SECONDARY]?.toColor() ?: base.secondary,
            onSecondary = palette[ColorRole.ON_SECONDARY]?.toColor() ?: base.onSecondary,
            secondaryContainer = palette[ColorRole.SECONDARY_CONTAINER]?.toColor()
                ?: base.secondaryContainer,
            onSecondaryContainer = palette[ColorRole.ON_SECONDARY_CONTAINER]?.toColor()
                ?: base.onSecondaryContainer,

            tertiary = palette[ColorRole.TERTIARY]?.toColor() ?: base.tertiary,
            onTertiary = palette[ColorRole.ON_TERTIARY]?.toColor() ?: base.onTertiary,
            tertiaryContainer = palette[ColorRole.TERTIARY_CONTAINER]?.toColor()
                ?: base.tertiaryContainer,
            onTertiaryContainer = palette[ColorRole.ON_TERTIARY_CONTAINER]?.toColor()
                ?: base.onTertiaryContainer,

            background = palette[ColorRole.BACKGROUND]?.toColor() ?: base.background,
            onBackground = palette[ColorRole.ON_BACKGROUND]?.toColor() ?: base.onBackground,
            surface = palette[ColorRole.SURFACE]?.toColor() ?: base.surface,
            onSurface = palette[ColorRole.ON_SURFACE]?.toColor() ?: base.onSurface,
            surfaceVariant = palette[ColorRole.SURFACE_VARIANT]?.toColor()
                ?: base.surfaceVariant,
            onSurfaceVariant = palette[ColorRole.ON_SURFACE_VARIANT]?.toColor()
                ?: base.onSurfaceVariant,
            surfaceTint = palette[ColorRole.SURFACE_TINT]?.toColor() ?: base.surfaceTint,
            surfaceBright = palette[ColorRole.SURFACE_BRIGHT]?.toColor() ?: base.surfaceBright,
            surfaceDim = palette[ColorRole.SURFACE_DIM]?.toColor() ?: base.surfaceDim,
            surfaceContainerLowest = palette[ColorRole.SURFACE_CONTAINER_LOWEST]?.toColor()
                ?: base.surfaceContainerLowest,
            surfaceContainerLow = palette[ColorRole.SURFACE_CONTAINER_LOW]?.toColor()
                ?: base.surfaceContainerLow,
            surfaceContainer = palette[ColorRole.SURFACE_CONTAINER]?.toColor()
                ?: base.surfaceContainer,
            surfaceContainerHigh = palette[ColorRole.SURFACE_CONTAINER_HIGH]?.toColor()
                ?: base.surfaceContainerHigh,
            surfaceContainerHighest = palette[ColorRole.SURFACE_CONTAINER_HIGHEST]?.toColor()
                ?: base.surfaceContainerHighest,

            inverseSurface = palette[ColorRole.INVERSE_SURFACE]?.toColor()
                ?: base.inverseSurface,
            inverseOnSurface = palette[ColorRole.INVERSE_ON_SURFACE]?.toColor()
                ?: base.inverseOnSurface,

            outline = palette[ColorRole.OUTLINE]?.toColor() ?: base.outline,
            outlineVariant = palette[ColorRole.OUTLINE_VARIANT]?.toColor()
                ?: base.outlineVariant,

            error = palette[ColorRole.ERROR]?.toColor() ?: base.error,
            onError = palette[ColorRole.ON_ERROR]?.toColor() ?: base.onError,
            errorContainer = palette[ColorRole.ERROR_CONTAINER]?.toColor()
                ?: base.errorContainer,
            onErrorContainer = palette[ColorRole.ON_ERROR_CONTAINER]?.toColor()
                ?: base.onErrorContainer,

            scrim = palette[ColorRole.SCRIM]?.toColor() ?: base.scrim
        )
    }

    /** ARGB Int → Compose Color */
    private fun Int.toColor(): Color = Color(this)
}
