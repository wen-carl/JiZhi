package com.jizhi.ui.theme

import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.core.view.WindowCompat
import com.jizhi.LocaleManager
import com.jizhi.core.data.theme.TonalSchemeBuilder
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.PresetPalettes
import com.jizhi.core.model.ThemeMode
import com.jizhi.ui.findActivity

/**
 * 应用主题
 *
 * @param themeConfig 主题配置（亮暗模式 + 配色）
 * @param fontFamily 应用级字体
 */
@Composable
fun JiZhiTheme(
    themeConfig: ThemeConfig = ThemeConfig.DEFAULT,
    fontFamily: FontFamily = FontFamily.Serif,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()

    val locale by LocaleManager.currentLocale.collectAsState()

    val localeContext = remember(locale) {
        if (activity != null) {
            val config = Configuration(activity.resources.configuration)
            config.setLocale(locale)
            config.setLocales(LocaleList(locale))
            activity.createConfigurationContext(config)
        } else {
            context
        }
    }

    val darkTheme = when (themeConfig.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = resolveColorScheme(
        themeConfig = themeConfig,
        dark = darkTheme,
        localeContext = localeContext
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            // 不设置 statusBarColor —— MainActivity 已 enableEdgeToEdge()，
            // 状态栏本应透明以显示页面背景色。强行填成主题色会形成一条
            // 纯色带，与下方内容硬边分割，显得突兀。
            // 这里只切换状态栏图标的明暗。
            //
            // isAppearanceLightStatusBars 的语义是「状态栏底色是浅色」，
            // 为 true 时系统才画深色图标 —— 所以取值应该是「不是暗色主题」，
            // 而不是「是不是暗色主题」。写反了会让两种主题下图标都与背景同色，
            // 整个状态栏看不见。
            //
            // 导航栏图标同理：enableEdgeToEdge() 的默认样式按**系统**深浅决定，
            // 而应用可以手动锁亮/锁暗，两者会打架，所以这里一并按应用主题覆盖。
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalAppFontFamily provides fontFamily) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(),
            content = content
        )
    }
}

/**
 * 按配置解析出实际的配色
 *
 * - 跟随壁纸：Material You 动态取色（Android 12+），其余系统回落到派生色
 * - 预设 / 自定义：由 tonal 算法从种子色派生
 */
@Composable
private fun resolveColorScheme(
    themeConfig: ThemeConfig,
    dark: Boolean,
    localeContext: android.content.Context
): ColorScheme {
    val useDynamic = themeConfig.palette == PaletteId.WALLPAPER &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    if (useDynamic) {
        return if (dark) {
            dynamicDarkColorScheme(localeContext)
        } else {
            dynamicLightColorScheme(localeContext)
        }
    }

    val seeds = PresetPalettes.seedsOf(themeConfig.palette)
        ?: themeConfig.customSeeds

    val palette = remember(seeds, dark) {
        TonalSchemeBuilder.build(seeds, dark)
    }

    return remember(palette, dark) {
        ColorSchemeMapper.toColorScheme(palette, dark)
    }
}
