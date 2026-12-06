package com.jizhi.ui.setting

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.jizhi.R
import com.jizhi.core.model.FontOption
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 设置页弹层
 *
 * 守住字体面板的两条契约：
 * - 字体列表还没读回来时给一句提示，而不是开一个空弹层
 * - 每行都用该字体本身渲染样张
 *
 * 文件名的截断要在真机字体度量下才看得出来 —— 那条用例在 instrumented 里。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingSheetsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun str(resId: Int): String = context.getString(resId)

    /** 一个自定义字体 —— [fileName] 会作为文件名显示 */
    private fun customFont(fileName: String) = FontOption(
        id = "custom_0",
        fontFamily = "/data/fonts/$fileName",
        isCustom = true,
        fontPath = "/data/fonts/$fileName"
    )

    @Test
    fun `字体列表为空时应显示空态提示`() {
        composeRule.setContent {
            JiZhiTheme {
                FontSheetContent(
                    currentFontId = "serif",
                    fontOptions = emptyList(),
                    onFontSelected = {},
                    onAddFontClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(str(R.string.select_font_empty)).assertIsDisplayed()
    }

    @Test
    fun `字体面板应渲染样张与字体名`() {
        composeRule.setContent {
            JiZhiTheme {
                FontSheetContent(
                    currentFontId = "custom_0",
                    fontOptions = listOf(customFont("my-font.ttf")),
                    onFontSelected = {},
                    onAddFontClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        // 样张 —— 用字体本身绘制
        composeRule.onNodeWithText(str(R.string.font_sample_text)).assertIsDisplayed()
        // 文件名
        composeRule.onNodeWithText("my-font.ttf").assertIsDisplayed()
    }

    @Test
    fun `色块网格弹层应列出预设色与自定义入口`() {
        composeRule.setContent {
            JiZhiTheme {
                SettingSheets(
                    state = SettingState.initial().copy(showColorSheet = true),
                    onIntent = {},
                    onNavigateToCustomTheme = {}
                )
            }
        }
        composeRule.waitForIdle()

        // 预设色：透明 / 纯白 / 纯黑 各一个
        composeRule.onNodeWithText(str(R.string.color_transparent)).assertExists()
        composeRule.onNodeWithText(str(R.string.color_white)).assertExists()
        composeRule.onNodeWithText(str(R.string.color_black)).assertExists()
        // 预设之外的颜色从「自定义颜色」进
        composeRule.onNodeWithText(str(R.string.custom_color)).assertExists()
    }

    @Test
    fun `色块网格弹层的内容应可滚动`() {
        composeRule.setContent {
            JiZhiTheme {
                SettingSheets(
                    state = SettingState.initial().copy(showColorSheet = true),
                    onIntent = {},
                    onNavigateToCustomTheme = {}
                )
            }
        }
        composeRule.waitForIdle()

        // ModalBottomSheet 的内容容器不带滚动 —— 内容一多（大字号下更甚），
        // 末行会被测量成 0 高度而点不到。这里守住「内容自带滚动」这条契约。
        composeRule.onNode(hasScrollAction()).assertExists()
    }

    @Test
    fun `配色弹层的编辑入口应触发跳转`() {
        var navigated = false
        composeRule.setContent {
            JiZhiTheme {
                SettingSheets(
                    state = SettingState.initial().copy(showThemePaletteSheet = true),
                    onIntent = {},
                    onNavigateToCustomTheme = { navigated = true }
                )
            }
        }
        composeRule.waitForIdle()

        // 配色弹层默认停在半屏（Material3 的 PartiallyExpanded 锚点），
        // 底部这行在视口外 —— 先滚进视口再点
        composeRule.onNodeWithText(str(R.string.theme_edit_custom)).performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(str(R.string.theme_edit_custom)).performClick()
        composeRule.waitForIdle()

        assertTrue("点「以当前配色为基础自定义」应触发跳转", navigated)
    }
}
