package com.jizhi.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jizhi.R
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import com.jizhi.ui.main.MainScreen
import com.jizhi.ui.main.MainViewModel
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Assert.assertEquals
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
 *
 * 文案一律通过 R.string 取值而非硬编码 —— 应用支持中英双语，
 * 设备语言不同则渲染出的文案也不同，硬编码会让测试随设备语言而失败。
 */
@RunWith(AndroidJUnit4::class)
class MainScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun str(resId: Int): String = context.getString(resId)

    /**
     * 等待首屏加载完成
     *
     * performClick 在节点不存在时会立即抛错、不等待，
     * 而加载是异步的 —— 必须先等状态就绪。
     */
    private fun MainViewModel.awaitLoaded() {
        composeTestRule.waitUntil(10_000) { state.value.sentence != null }
    }

    private fun viewModel(repository: FakeSentenceRepository) = MainViewModel(
        context = context,
        repository = repository,
        widgetPreferences = DefaultWidgetPreferences(context),
        widgetCache = WidgetCache(context)
    )

    @Test
    fun 加载后显示今日诗句与标题() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }
        viewModel.awaitLoaded()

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
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }
        viewModel.awaitLoaded()

        // 初始为第一条
        composeTestRule.onNodeWithText("帘外五更风，消受晓寒时节。").assertIsDisplayed()

        // 首屏加载本身会请求一次「今日句」，故此处记录增量
        val callsBefore = repository.networkCallCount

        composeTestRule.onNodeWithText(str(R.string.shuffle_button)).performClick()
        composeTestRule.waitUntil(10_000) {
            viewModel.state.value.sentence?.id == "b"
        }

        // 换一句后应显示另一条，且不发起新的网络请求
        composeTestRule.onNodeWithText("争教清夜负清光。").assertIsDisplayed()
        assertEquals(
            "「换一句」不应发起网络请求",
            callsBefore,
            repository.networkCallCount
        )
    }

    @Test
    fun 刷新与换一句是两个独立动作() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }
        viewModel.awaitLoaded()

        composeTestRule.onNodeWithText(str(R.string.shuffle_button)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.refresh_button)).assertIsDisplayed()
    }

    @Test
    fun 点击收藏后状态翻转() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }
        viewModel.awaitLoaded()

        assertFalse("初始应为未收藏", viewModel.state.value.isFavorite)

        composeTestRule.onNode(hasContentDescription(str(R.string.content_description_favorite)))
            .performClick()
        composeTestRule.waitUntil(10_000) { viewModel.state.value.isFavorite }

        assertTrue("点击后应为已收藏", viewModel.state.value.isFavorite)
        assertTrue(repository.sentences.value.first().isFavorite)
    }
}
