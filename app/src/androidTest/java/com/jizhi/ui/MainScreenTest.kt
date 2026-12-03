package com.jizhi.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import com.jizhi.ui.main.MainScreen
import com.jizhi.ui.main.MainViewModel
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 主屏 UI 测试
 *
 * ViewModel 手工构造并注入 Fake Repository —— 无需 Hilt 测试基建，
 * 也不会发起真实网络请求。
 */
@RunWith(AndroidJUnit4::class)
class MainScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun 加载后显示今日诗句与标题() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = MainViewModel(context, repository, WidgetPreferences(context), WidgetCache(context))

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("帘外五更风，消受晓寒时节。").assertIsDisplayed()
        composeTestRule.onNodeWithText("好事近·帘外五更风").assertIsDisplayed()
    }

    @Test
    fun 换一句会切换到另一条且不发起网络请求() {
        val repository = FakeSentenceRepository(
            listOf(
                fakeSentence(id = "a", content = "帘外五更风，消受晓寒时节。"),
                fakeSentence(id = "b", content = "争教清夜负清光。")
            )
        )
        val viewModel = MainViewModel(context, repository, WidgetPreferences(context), WidgetCache(context))

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }

        // 初始为第一条
        composeTestRule.onNodeWithText("帘外五更风，消受晓寒时节。").assertIsDisplayed()

        composeTestRule.onNodeWithText("换一句").performClick()
        composeTestRule.waitForIdle()

        // 换一句后应显示另一条，且不触发网络请求
        composeTestRule.onNodeWithText("争教清夜负清光。").assertIsDisplayed()
        assertFalse("「换一句」不应发起网络请求", repository.networkCalled)
    }

    @Test
    fun 刷新与换一句是两个独立动作() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = MainViewModel(context, repository, WidgetPreferences(context), WidgetCache(context))

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithText("换一句").assertIsDisplayed()
        composeTestRule.onNodeWithText("刷新").assertIsDisplayed()
    }

    @Test
    fun 点击收藏后状态翻转() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = MainViewModel(context, repository, WidgetPreferences(context), WidgetCache(context))

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }

        composeTestRule.waitForIdle()
        assertFalse("初始应为未收藏", viewModel.state.value.isFavorite)

        composeTestRule.onNode(hasContentDescription("喜欢")).performClick()
        composeTestRule.waitForIdle()

        assertTrue("点击后应为已收藏", viewModel.state.value.isFavorite)
        assertTrue(repository.sentences.value.first().isFavorite)
    }
}
