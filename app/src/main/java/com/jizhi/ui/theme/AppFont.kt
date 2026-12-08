package com.jizhi.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import com.jizhi.core.model.FontFamilyName
import com.jizhi.core.model.FontOption

/**
 * 应用级字体
 *
 * 设置页选择的字体通过它下发给所有页面，
 * 避免在每个 Text 上重复指定字体。
 */
val LocalAppFontFamily: ProvidableCompositionLocal<FontFamily> =
    compositionLocalOf { FontFamily.Serif }

/**
 * 由字体选项构造 Compose 字体
 *
 * 自定义 ttf/otf 通过 [android.graphics.Typeface] 包装；
 * 系统字体直接用对应的 [FontFamily]。
 */
@Composable
fun rememberAppFontFamily(fontOption: FontOption?): FontFamily = remember(fontOption) {
    when {
        fontOption == null -> FontFamily.Serif

        fontOption.isCustom -> fontOption.fontPath?.let { path ->
            runCatching { FontFamily(android.graphics.Typeface.createFromFile(path)) }
                .getOrDefault(FontFamily.Serif)
        } ?: FontFamily.Serif

        fontOption.fontFamily == FontFamilyName.SANS_SERIF -> FontFamily.SansSerif
        fontOption.fontFamily == FontFamilyName.MONOSPACE -> FontFamily.Monospace
        fontOption.fontFamily == FontFamilyName.SERIF -> FontFamily.Serif
        else -> FontFamily.Default
    }
}
