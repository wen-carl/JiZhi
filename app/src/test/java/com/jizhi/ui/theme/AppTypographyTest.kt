package com.jizhi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontFamily
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 全局排版必须跟随应用字体
 *
 * 设置页能选字体，但排版表里写死了 [FontFamily.Default]，
 * 于是「应用字体」这个设置对界面文字完全无效 —— 这个测试守住那条线。
 *
 * [labelLarge] 是关键：它原本没有被排版表覆写，
 * 只改三个 style 会导致标题用衬线、按钮用黑体的混搭。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppTypographyTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `全局排版应跟随应用字体`() {
        var bodyLarge: FontFamily? = null
        var titleLarge: FontFamily? = null
        var labelLarge: FontFamily? = null

        composeRule.setContent {
            JiZhiTheme(fontFamily = FontFamily.Monospace) {
                bodyLarge = MaterialTheme.typography.bodyLarge.fontFamily
                titleLarge = MaterialTheme.typography.titleLarge.fontFamily
                labelLarge = MaterialTheme.typography.labelLarge.fontFamily
            }
        }
        composeRule.waitForIdle()

        assertEquals(FontFamily.Monospace, bodyLarge)
        assertEquals(FontFamily.Monospace, titleLarge)
        assertEquals(FontFamily.Monospace, labelLarge)
    }
}
