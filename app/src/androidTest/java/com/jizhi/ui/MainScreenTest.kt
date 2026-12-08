package com.jizhi.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jizhi.R
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.core.model.LineBreakMode
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import com.jizhi.ui.main.MainScreen
import com.jizhi.ui.main.MainViewModel
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking
import kotlin.math.abs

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
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()
    }

    private fun viewModel(repository: FakeSentenceRepository) = MainViewModel(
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

    /**
     * 诗句在卡片里居中
     *
     * 这条盯的是一个容易复发的坑：诗句那层 Column 放在 `BoxWithConstraints` 里，
     * 而它的 `propagateMinConstraints` 默认是 false —— 给内容的约束是
     * `copyMaxDimensions()`，minWidth = 0。不让那层 Column 自己撑满宽度，
     * 它就只按最宽那行收缩，再被摆到盒子左上角，
     * 里面的 `horizontalAlignment` 只是在这条窄列里居中，整块诗看起来仍是贴左的。
     *
     * 用例必须用**短句**：诗句长度接近卡片宽度时，两种排版量到的位置一样，
     * 断言怎么写都会通过，等于没测。
     */
    @Test
    fun 诗句在卡片里水平居中() {
        val repository = FakeSentenceRepository(listOf(fakeSentence(content = "春眠不觉晓")))
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }
        viewModel.awaitLoaded()
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().getUnclippedBoundsInRoot()
        // 必须用未合并的语义树 —— 卡片是可点击的，语义会向下合并，
        // onNodeWithText 默认匹配到的是卡片本身，量到的是卡片边界（本来就居中），
        // 断言再怎么做都成立，量不到诗句真正的位置。
        val poemBounds = composeTestRule
            .onNodeWithText("春眠不觉晓", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        val rootCenter = (rootBounds.left + rootBounds.right) / 2
        val poemCenter = (poemBounds.left + poemBounds.right) / 2
        assertTrue(
            "诗句应水平居中（实得中心 $poemCenter，屏幕中心 $rootCenter）",
            abs((poemCenter - rootCenter).value) < 1f
        )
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
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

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
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        assertTrue("点击后应为已收藏", viewModel.state.value.isFavorite)
        assertTrue(repository.sentences.value.first().isFavorite)
    }

    /**
     * 从其他页面返回首页时，诗不能被重新加载
     *
     * 导航离开首页时，首页的组合会被销毁；返回时重新组合。
     * 加载曾挂在组合的 LaunchedEffect 上，于是每返回一次首页
     * 就重跑一次加载 —— 诗被换掉，页面还闪一下 loading。
     *
     * 这里用「把首页从组合里摘掉再放回去」模拟那次销毁与重建。
     */
    @Test
    fun 从其他页面返回时诗不变也不重新请求() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = viewModel(repository)

        var onHome by mutableStateOf(true)

        composeTestRule.setContent {
            JiZhiTheme {
                if (onHome) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
        viewModel.awaitLoaded()
        composeTestRule.onNodeWithText("帘外五更风，消受晓寒时节。").assertIsDisplayed()

        val callsBefore = repository.networkCallCount

        // 离开首页（组合被销毁）
        composeTestRule.runOnIdle { onHome = false }
        composeTestRule.waitForIdle()
        // 返回首页（组合被重建）
        composeTestRule.runOnIdle { onHome = true }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("帘外五更风，消受晓寒时节。").assertIsDisplayed()
        assertEquals(
            "返回首页不应重新加载诗词",
            callsBefore,
            repository.networkCallCount
        )
    }

    /**
     * 双击空白处进出全屏，顶栏与按钮行的退场
     *
     * 全屏是这一页唯一的手势入口：双击空白进、再双击出。
     * 退场的东西有两处 —— 顶栏整条收起、按钮行收起 ——
     * 都要真的从组合里消失，而不是只把 alpha 压到 0。
     *
     * 双击点必须落在卡片上方的空白处：卡片自身可点，点了会进详情页。
     */
    @Test
    fun 双击空白进出全屏时顶栏与按钮同步退场() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = viewModel(repository)

        var density = 1f
        composeTestRule.setContent {
            density = LocalDensity.current.density
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }
        viewModel.awaitLoaded()
        composeTestRule.waitForIdle()

        val shuffleLabel = str(R.string.shuffle_button)
        val titleLabel = str(R.string.app_bar_title)

        // 卡片是可点击的，语义会向下合并 ——
        // 默认匹配到的是卡片本身，量到的就是卡片边界
        val cardBounds = composeTestRule
            .onNodeWithText("帘外五更风，消受晓寒时节。")
            .getUnclippedBoundsInRoot()
        // 双击点落在卡片上方的空白处：卡片自身可点，点了会进详情页
        val blankPoint = Offset(
            x = ((cardBounds.left + cardBounds.right) / 2).value * density,
            y = (cardBounds.top - 60.dp).value * density
        )

        composeTestRule.onRoot().performTouchInput { doubleClick(blankPoint) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(shuffleLabel).assertDoesNotExist()
        composeTestRule.onNodeWithText(titleLabel).assertDoesNotExist()
        // 诗句始终在，只是外框退场
        composeTestRule.onNodeWithText("帘外五更风，消受晓寒时节。").assertIsDisplayed()

        // 再双击一次退出全屏，按钮与顶栏都要回来
        composeTestRule.onRoot().performTouchInput { doubleClick(blankPoint) }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(shuffleLabel).assertIsDisplayed()
        composeTestRule.onNodeWithText(titleLabel).assertIsDisplayed()
    }

    /**
     * 点收藏不能让诗句重播一遍
     *
     * 收藏会改到 Sentence.isFavorite —— 若拿整个 Sentence 当诗句切换的 key，
     * 每次点收藏心形都会把整首诗淡出再淡入一遍，看着像闪了一下。
     *
     * 断言方式：冻结时钟，在收藏触发后的 100ms 采样。
     * 诗句若正在重播，过渡期里新旧两份内容同时存在，
     * 同一句诗会对应两个语义节点。
     */
    @Test
    fun 点收藏时诗句不重播() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val viewModel = viewModel(repository)

        composeTestRule.setContent {
            JiZhiTheme {
                MainScreen(viewModel = viewModel)
            }
        }
        viewModel.awaitLoaded()
        composeTestRule.waitForIdle()

        val poem = "帘外五更风，消受晓寒时节。"

        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule
                .onNodeWithContentDescription(str(R.string.content_description_favorite))
                .performClick()
            composeTestRule.mainClock.advanceTimeBy(100)

            // 收藏确实翻了就说明点击已经生效 ——
            // 否则「只有一个节点」只是因为点击还没被处理，断言等于没测
            assertTrue("收藏应已翻转", viewModel.state.value.isFavorite)

            val nodes = composeTestRule
                .onAllNodesWithText(poem, useUnmergedTree = true)
                .fetchSemanticsNodes()
            assertEquals("点收藏不该让诗句重播", 1, nodes.size)
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }
}
