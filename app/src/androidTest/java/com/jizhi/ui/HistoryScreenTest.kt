package com.jizhi.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jizhi.R
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.core.model.LineBreakMode
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import com.jizhi.ui.history.HistoryScreen
import com.jizhi.ui.history.HistoryViewModel
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Before
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking

/**
 * 历史页 UI 测试
 */
@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun str(resId: Int): String = context.getString(resId)

    private fun viewModel(repository: FakeSentenceRepository) = HistoryViewModel(
        context = context,
        repository = repository,
        widgetPreferences = DefaultWidgetPreferences(context),
        widgetCache = WidgetCache(context)
    )

    /**
     * 把换行模式钉死成「默认」
     *
     * 换行模式存在真实的 DataStore 里 —— 设备上残留的设置（比如上次手动
     * 切成了「智能标点」）会改变诗词的断行，渲染结果随设备状态而变。
     * 测试必须自己规定渲染条件，否则同一份代码在不同的设备上结论不同。
     */
    @Before
    fun resetLineBreakMode() {
        runBlocking {
            DefaultWidgetPreferences(context).saveLineBreakMode(LineBreakMode.DEFAULT)
        }
    }

    @Test
    fun 列出历史诗句() {
        val repository = FakeSentenceRepository(
            listOf(
                fakeSentence(id = "a", content = "帘外五更风，消受晓寒时节。"),
                fakeSentence(id = "b", content = "争教清夜负清光。")
            )
        )
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                HistoryScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.sentences.size == 2 }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("帘外五更风，消受晓寒时节。").assertIsDisplayed()
        composeTestRule.onNodeWithText("争教清夜负清光。").assertIsDisplayed()
    }

    @Test
    fun 点击收藏后列表项状态翻转() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                HistoryScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.sentences.isNotEmpty() }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        assertFalse("初始应为未收藏", viewModel.state.value.sentences.first().isFavorite)

        composeTestRule.onNode(hasContentDescription(str(R.string.favorite_add))).performClick()
        composeTestRule.waitUntil(10_000) {
            viewModel.state.value.sentences.firstOrNull()?.isFavorite == true
        }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        assertTrue("点击后应为已收藏", viewModel.state.value.sentences.first().isFavorite)
    }

    @Test
    fun 删除按钮存在() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                HistoryScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.sentences.isNotEmpty() }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("帘外五更风，消受晓寒时节。").assertIsDisplayed()

        val deleteNodes = composeTestRule
            .onAllNodes(hasContentDescription(str(R.string.delete_action)))
            .fetchSemanticsNodes()
        assertTrue("应存在删除按钮", deleteNodes.isNotEmpty())
    }
}
