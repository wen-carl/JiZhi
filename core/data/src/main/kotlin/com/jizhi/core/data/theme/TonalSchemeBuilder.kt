package com.jizhi.core.data.theme

import android.annotation.SuppressLint
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.TonalPalette
import com.jizhi.core.model.ColorRole
import com.jizhi.core.model.PaletteColors
import com.jizhi.core.model.ThemeSeeds

/**
 * 用 Material 官方 HCT 算法从种子色派生完整配色
 *
 * 每个槽位独立派生一个 [TonalPalette]，再按 Material 的 tone 编号取色。
 * 亮/暗两套取不同的 tone，因此用户只需配置一次。
 *
 * 取色用到 `TonalPalette.tone()` 与 `Hct.toInt()`，二者在
 * `com.google.android.material:material` 中带 `@RestrictTo(LIBRARY_GROUP)`
 * （官方把它们单独发布成 `material-color-utilities` artifact 就是为了绕开这个限制，
 * 而该 artifact 在本项目的镜像源上不可得），故在此局部抑制该检查。
 */
@SuppressLint("RestrictedApi")
object TonalSchemeBuilder {

    // ==================== tone 编号 ====================

    /** 亮色主色 */
    private const val LIGHT_PRIMARY = 40
    private const val LIGHT_ON_PRIMARY = 100
    private const val LIGHT_CONTAINER = 90
    private const val LIGHT_ON_CONTAINER = 30

    /** 暗色主色 */
    private const val DARK_PRIMARY = 80
    private const val DARK_ON_PRIMARY = 20
    private const val DARK_CONTAINER = 30
    private const val DARK_ON_CONTAINER = 90

    /** 亮色表面 */
    private const val LIGHT_SURFACE = 98
    private const val LIGHT_ON_SURFACE = 10
    private const val LIGHT_SURFACE_VARIANT = 90
    private const val LIGHT_ON_SURFACE_VARIANT = 30

    /** 暗色表面 */
    private const val DARK_SURFACE = 6
    private const val DARK_ON_SURFACE = 90
    private const val DARK_SURFACE_VARIANT = 30
    private const val DARK_ON_SURFACE_VARIANT = 80

    /**
     * 派生完整配色
     *
     * @param seeds 四个种子色
     * @param dark 是否为暗色模式
     */
    fun build(seeds: ThemeSeeds, dark: Boolean): PaletteColors {
        val primary = paletteOf(seeds.primary)
        val secondary = paletteOf(seeds.secondary)
        val tertiary = paletteOf(seeds.tertiary)
        val background = paletteOf(seeds.background)

        val colors = mutableMapOf<ColorRole, Int>()

        // 主色家族
        colors[ColorRole.PRIMARY] = primary.colorAt(if (dark) DARK_PRIMARY else LIGHT_PRIMARY)
        colors[ColorRole.ON_PRIMARY] = primary.colorAt(if (dark) DARK_ON_PRIMARY else LIGHT_ON_PRIMARY)
        colors[ColorRole.PRIMARY_CONTAINER] =
            primary.colorAt(if (dark) DARK_CONTAINER else LIGHT_CONTAINER)
        colors[ColorRole.ON_PRIMARY_CONTAINER] =
            primary.colorAt(if (dark) DARK_ON_CONTAINER else LIGHT_ON_CONTAINER)
        colors[ColorRole.INVERSE_PRIMARY] =
            primary.colorAt(if (dark) LIGHT_PRIMARY else DARK_PRIMARY)

        // 次色家族
        colors[ColorRole.SECONDARY] = secondary.colorAt(if (dark) DARK_PRIMARY else LIGHT_PRIMARY)
        colors[ColorRole.ON_SECONDARY] =
            secondary.colorAt(if (dark) DARK_ON_PRIMARY else LIGHT_ON_PRIMARY)
        colors[ColorRole.SECONDARY_CONTAINER] =
            secondary.colorAt(if (dark) DARK_CONTAINER else LIGHT_CONTAINER)
        colors[ColorRole.ON_SECONDARY_CONTAINER] =
            secondary.colorAt(if (dark) DARK_ON_CONTAINER else LIGHT_ON_CONTAINER)

        // 第三色家族
        colors[ColorRole.TERTIARY] = tertiary.colorAt(if (dark) DARK_PRIMARY else LIGHT_PRIMARY)
        colors[ColorRole.ON_TERTIARY] =
            tertiary.colorAt(if (dark) DARK_ON_PRIMARY else LIGHT_ON_PRIMARY)
        colors[ColorRole.TERTIARY_CONTAINER] =
            tertiary.colorAt(if (dark) DARK_CONTAINER else LIGHT_CONTAINER)
        colors[ColorRole.ON_TERTIARY_CONTAINER] =
            tertiary.colorAt(if (dark) DARK_ON_CONTAINER else LIGHT_ON_CONTAINER)

        // 表面家族
        colors[ColorRole.BACKGROUND] = background.colorAt(if (dark) DARK_SURFACE else LIGHT_SURFACE)
        colors[ColorRole.ON_BACKGROUND] =
            background.colorAt(if (dark) DARK_ON_SURFACE else LIGHT_ON_SURFACE)
        colors[ColorRole.SURFACE] = background.colorAt(if (dark) DARK_SURFACE else LIGHT_SURFACE)
        colors[ColorRole.ON_SURFACE] =
            background.colorAt(if (dark) DARK_ON_SURFACE else LIGHT_ON_SURFACE)
        colors[ColorRole.SURFACE_VARIANT] =
            background.colorAt(if (dark) DARK_SURFACE_VARIANT else LIGHT_SURFACE_VARIANT)
        colors[ColorRole.ON_SURFACE_VARIANT] =
            background.colorAt(if (dark) DARK_ON_SURFACE_VARIANT else LIGHT_ON_SURFACE_VARIANT)
        colors[ColorRole.SURFACE_TINT] = colors.getValue(ColorRole.PRIMARY)

        // 表面容器层级
        colors[ColorRole.SURFACE_CONTAINER_LOWEST] = background.colorAt(if (dark) 4 else 100)
        colors[ColorRole.SURFACE_CONTAINER_LOW] = background.colorAt(if (dark) 10 else 96)
        colors[ColorRole.SURFACE_CONTAINER] = background.colorAt(if (dark) 12 else 94)
        colors[ColorRole.SURFACE_CONTAINER_HIGH] = background.colorAt(if (dark) 17 else 92)
        colors[ColorRole.SURFACE_CONTAINER_HIGHEST] = background.colorAt(if (dark) 22 else 90)
        colors[ColorRole.SURFACE_BRIGHT] = background.colorAt(if (dark) 24 else 98)
        colors[ColorRole.SURFACE_DIM] = background.colorAt(if (dark) 6 else 87)

        // 反色
        colors[ColorRole.INVERSE_SURFACE] = background.colorAt(if (dark) 90 else 20)
        colors[ColorRole.INVERSE_ON_SURFACE] = background.colorAt(if (dark) 20 else 90)

        // 描边
        colors[ColorRole.OUTLINE] = background.colorAt(if (dark) 60 else 50)
        colors[ColorRole.OUTLINE_VARIANT] = background.colorAt(if (dark) 30 else 80)

        // 错误色沿用 Material 默认值，不跟随用户种子
        colors[ColorRole.ERROR] = if (dark) 0xFFFFB4AB.toInt() else 0xFFBA1A1A.toInt()
        colors[ColorRole.ON_ERROR] = if (dark) 0xFF690005.toInt() else 0xFFFFFFFF.toInt()
        colors[ColorRole.ERROR_CONTAINER] =
            if (dark) 0xFF93000A.toInt() else 0xFFFFDAD6.toInt()
        colors[ColorRole.ON_ERROR_CONTAINER] =
            if (dark) 0xFFFFDAD6.toInt() else 0xFF410002.toInt()

        colors[ColorRole.SCRIM] = 0xFF000000.toInt()

        return PaletteColors(colors)
    }

    /** 取某个 tone 的颜色 */
    private fun TonalPalette.colorAt(tone: Int): Int = tone(tone)

    /**
     * 由种子色建立色调阶梯
     *
     * 全透明或非法色退化为不透明黑，避免派生崩溃。
     */
    private fun paletteOf(seed: Int): TonalPalette {
        val alpha = (seed shr 24) and 0xFF
        val opaque = if (alpha == 0) 0xFF000000.toInt() else seed or (0xFF shl 24)
        return TonalPalette.fromHct(Hct.fromInt(opaque))
    }
}
