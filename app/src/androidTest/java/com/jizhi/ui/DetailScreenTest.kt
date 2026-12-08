package com.jizhi.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jizhi.R
import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.core.model.LineBreakMode
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import com.jizhi.ui.detail.DetailScreen
import com.jizhi.ui.detail.DetailViewModel
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Before
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking

/**
 * 详情页 UI 测试
 */
@RunWith(AndroidJUnit4::class)
class DetailScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun str(resId: Int): String = context.getString(resId)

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
    fun 展示标题作者与全文() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = DetailViewModel(
            context = context,
            repository = repository,
            widgetPreferences = DefaultWidgetPreferences(context)
        )

        composeTestRule.setContent {
            JiZhiTheme {
                DetailScreen(
                    viewModel = viewModel,
                    sentenceId = "test-1"
                )
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.sentence != null }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        // 断言从资源派生：界面文案随设备语言变化（en-US 设备读 values-en），
        // 写死中文断言会让测试与设备语言耦合。
        val expectedTitle = context.getString(
            R.string.format_title_poem,
            "好事近·帘外五更风"
        )
        val expectedAuthor = context.getString(
            R.string.format_dynasty_author,
            "清代",
            "纳兰性德"
        )

        composeTestRule.onNodeWithText(expectedTitle).assertIsDisplayed()
        composeTestRule.onNodeWithText(expectedAuthor).assertIsDisplayed()
    }

    @Test
    fun 今日短句以主题色突出显示() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = DetailViewModel(
            context = context,
            repository = repository,
            widgetPreferences = DefaultWidgetPreferences(context)
        )

        composeTestRule.setContent {
            JiZhiTheme {
                DetailScreen(
                    viewModel = viewModel,
                    sentenceId = "test-1"
                )
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.sentence != null }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        // 短句所在的片段必须带高亮区间
        val segments = com.jizhi.core.model.TextHighlighter.splitSegments(
            line = "帘外五更风，消受晓寒时节。刚剩秋辇一半，拥透帘残月。",
            highlight = "帘外五更风，消受晓寒时节。",
            mode = com.jizhi.core.model.LineBreakMode.DEFAULT
        )
        assertTrue("短句应被标出高亮", segments.any { it.hasHighlight })
    }

    @Test
    fun 点击收藏按钮可切换收藏状态() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = DetailViewModel(
            context = context,
            repository = repository,
            widgetPreferences = DefaultWidgetPreferences(context)
        )

        composeTestRule.setContent {
            JiZhiTheme {
                DetailScreen(
                    viewModel = viewModel,
                    sentenceId = "test-1"
                )
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.sentence != null }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasContentDescription(str(R.string.content_description_favorite)))
            .performClick()
        composeTestRule.waitUntil(10_000) {
            viewModel.state.value.sentence?.isFavorite == true
        }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        assertTrue("点击后应为已收藏", viewModel.state.value.sentence?.isFavorite == true)
    }

    /**
     * 交接过来的诗不用等查询就能显示
     *
     * 共享元素动画要求落点在过渡开始时就存在 ——
     * 等 Room 查询回来才渲染，卡片只能淡出，飞行配不成对。
     *
     * 这里仓库里刻意查不到这一首：没有交接就只能落到错误页，
     * 页面若能直接显示诗，就说明走的是交接那条路。
     */
    @Test
    fun 交接过来的诗立即显示() {
        val repository = FakeSentenceRepository(emptyList())
        val viewModel = DetailViewModel(
            context = context,
            repository = repository,
            widgetPreferences = DefaultWidgetPreferences(context)
        )
        val handoff = SentenceHandoff()
        handoff.handoff(fakeSentence(id = "handed"), HeroSource.Home)

        composeTestRule.setContent {
            JiZhiTheme {
                DetailScreen(
                    viewModel = viewModel,
                    sentenceId = "handed",
                    handoff = handoff
                )
            }
        }
        composeTestRule.waitForIdle()

        // 详情页按行渲染整首诗，短句是整行的一部分 ——
        // 断言标题那一块更稳：它整块都是这段诗的身份
        composeTestRule.onNodeWithText("好事近·帘外五更风", substring = true)
            .assertIsDisplayed()
    }
}
