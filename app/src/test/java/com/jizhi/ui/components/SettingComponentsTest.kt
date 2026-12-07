package com.jizhi.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 通用设置组件
 *
 * 这些组件会被后续的设置页重构大量复用，
 * 所以这里守住它们最基本的渲染契约。
 *
 * 位置断言有两个前提，缺了就会变成摆设：
 * - **NATIVE 图形模式**：LEGACY 模式的 stub 字体量不出真实字形 ——
 *   「标题」两个汉字宽只有 3dp、高 35dp（真实是 34dp × 24dp），
 *   行内那 6dp 的偏移会被假度量吞掉。
 * - **与截图测试同一套限定符**（xhdpi）：标题盒子的高度随限定符变 ——
 *   默认限定符下是 24dp，正好和图标等高，图标与标题怎么对齐都看不出差别；
 *   截图测试用的限定符下是 19dp，比图标矮 5dp，对齐方式才会露馅。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class SettingComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `AppCard 应渲染其内容`() {
        composeRule.setContent {
            JiZhiTheme { AppCard { Text("卡片内容") } }
        }
        composeRule.onNodeWithText("卡片内容").assertExists()
    }

    @Test
    fun `SettingRow 应渲染标题说明与当前值`() {
        composeRule.setContent {
            JiZhiTheme {
                SettingRow(title = "标题", subtitle = "说明", value = "当前值")
            }
        }
        composeRule.onNodeWithText("标题").assertExists()
        composeRule.onNodeWithText("说明").assertExists()
        composeRule.onNodeWithText("当前值").assertExists()
    }

    @Test
    fun `SettingRow 的 control 应被渲染`() {
        composeRule.setContent {
            JiZhiTheme {
                SettingRow(title = "标题", control = { Text("内联控件") })
            }
        }
        composeRule.onNodeWithText("内联控件").assertExists()
    }

    @Test
    fun `没有副标题时标题应在行内垂直居中`() {
        composeRule.setContent {
            JiZhiTheme {
                Box(modifier = Modifier.testTag(ROW_TAG)) {
                    // 带图标、用拉丁标题 —— 中文标题的盒子有 23.5dp（和 24dp 的图标几乎等高），
                    // 拉丁标题只有 19dp：只有这一种组合才量得出「图标与标题是否同一条中线」，
                    // 也就才守得住「标题居中于行」。
                    SettingRow(title = "Learn more", icon = Icons.Filled.Public)
                }
            }
        }
        // 没有副标题时内容只有一行，最小高度撑出的余量若全堆在下面，
        // 标题就会往上飘半行 —— 这里守住它落在行的正中。
        val row = composeRule.onNodeWithTag(ROW_TAG).fetchSemanticsNode().boundsInRoot
        val title = composeRule.onNodeWithText("Learn more").fetchSemanticsNode().boundsInRoot
        assertEquals(row.center.y, title.center.y, TOLERANCE)
    }

    @Test
    fun `当前值应相对标题与副标题整组垂直居中`() {
        composeRule.setContent {
            JiZhiTheme {
                Box(modifier = Modifier.testTag(ROW_TAG)) {
                    SettingRow(title = "标题", subtitle = "说明", value = "当前值")
                }
            }
        }
        val title = composeRule.onNodeWithText("标题").fetchSemanticsNode().boundsInRoot
        val subtitle = composeRule.onNodeWithText("说明").fetchSemanticsNode().boundsInRoot
        val value = composeRule.onNodeWithText("当前值").fetchSemanticsNode().boundsInRoot
        // 当前值与「标题+副标题」是同一级别，居中于这一整组，而不是标题那一行
        assertEquals((title.top + subtitle.bottom) / 2f, value.center.y, TOLERANCE)
    }

    private companion object {
        const val ROW_TAG = "settingRow"
        const val TOLERANCE = 0.5f
    }
}
