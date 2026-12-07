package com.jizhi.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 应用排版
 *
 * 所有样式都跟随 [LocalAppFontFamily] —— 设置页选的字体要真的作用到界面上，
 * 否则「应用字体」这个设置等于摆设。
 *
 * 用 Typography 的次构造传入 fontFamily：没显式给字体的样式会继承它，
 * 避免出现「标题用衬线、按钮用黑体」的混搭。
 */
@Composable
fun appTypography(): Typography {
    val font: FontFamily = LocalAppFontFamily.current
    // remember：Typography 是普通类（没覆写 equals），每次重组合都 new 一个新实例的话，
    // MaterialTheme.typography 每次都是新对象，读它的 Text 全部会失效重组合
    return remember(font) {
        buildTypography(font)
    }
}

private fun buildTypography(font: FontFamily): Typography =
    Typography(
        fontFamily = font,
        bodyLarge = TextStyle(
            fontFamily = font,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.5.sp
        ),
        titleLarge = TextStyle(
            fontFamily = font,
            fontWeight = FontWeight.Normal,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = font,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.5.sp
        )
    )
