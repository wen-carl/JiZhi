package com.jizhi.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jizhi.LanguageConstants
import com.jizhi.LocaleManager
import com.jizhi.R
import com.jizhi.core.data.db.JiZhiDatabase
import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.repo.HistoryCleaner
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.testing.FakeWidgetPreferences
import com.jizhi.ui.setting.SettingScreen
import com.jizhi.ui.setting.SettingViewModel
import com.jizhi.ui.theme.JiZhiTheme
import com.jizhi.ui.theme.ThemeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 设置页 UI 测试
 *
 * 重点验证主题切换链路：设置页 → ViewModel → ThemeManager → 全局生效。
 */
@RunWith(AndroidJUnit4::class)
class SettingScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    // 用内存数据库构造真实的 HistoryCleaner —— 它只依赖 SentenceDao，
    // 内存库足够覆盖「改保留条数 → 裁剪历史」这条路径
    private val database = Room.inMemoryDatabaseBuilder(context, JiZhiDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    private fun str(resId: Int): String = context.getString(resId)

    private fun viewModel(prefs: WidgetPreferences = DefaultWidgetPreferences(context)) =
        SettingViewModel(
            context = context,
            widgetPreferences = prefs,
            historyCleaner = HistoryCleaner(
                database.sentenceDao(),
                WidgetCache(context),
                Dispatchers.IO
            )
        )

    @After
    fun tearDown() {
        database.close()
    }

    /**
     * 把某个文案滚进视口
     *
     * 设置页打平后比一屏长，下半部分的行还没被合成 ——
     * 不先滚过去就断言，节点根本不存在，失败原因会指向「找不到节点」而不是「没显示」。
     */
    private fun scrollToText(text: String) {
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        composeTestRule.waitForIdle()
    }

    @Test
    fun 设置首页应列出全部设置项() {
        val viewModel = viewModel()

        composeTestRule.setContent {
            JiZhiTheme {
                SettingScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(str(R.string.theme_mode)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.theme_palette)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.app_font)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.line_break_poem_display)).assertIsDisplayed()
        scrollToText(str(R.string.widget_update_interval))
        composeTestRule.onNodeWithText(str(R.string.widget_update_interval)).assertIsDisplayed()
        scrollToText(str(R.string.widget_background_color))
        composeTestRule.onNodeWithText(str(R.string.widget_background_color)).assertIsDisplayed()
        scrollToText(str(R.string.widget_text_color))
        composeTestRule.onNodeWithText(str(R.string.widget_text_color)).assertIsDisplayed()
        scrollToText(str(R.string.history_keep_count))
        composeTestRule.onNodeWithText(str(R.string.history_keep_count)).assertIsDisplayed()
        scrollToText(str(R.string.language_setting))
        composeTestRule.onNodeWithText(str(R.string.language_setting)).assertIsDisplayed()
    }

    @Test
    fun 打开更新频率面板应列出全部选项() {
        val viewModel = viewModel()
        composeTestRule.setContent {
            JiZhiTheme { SettingScreen(viewModel = viewModel) }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
        composeTestRule.waitForIdle()

        scrollToText(str(R.string.widget_update_interval))
        composeTestRule.onNodeWithText(str(R.string.widget_update_interval)).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.showIntervalSheet }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(str(R.string.select_interval)).assertIsDisplayed()

        // 九个选项都要在弹层里 —— 只断言标题的话，选项列表整个消失也测不出来。
        //
        // 用 hasRole(Role.RadioButton) 限定：选项文案也会出现在设置主页那一行的
        // 当前值里（如「1 小时」），不加限定会命中两个节点。
        listOf(
            R.string.interval_15_min,
            R.string.interval_30_min,
            R.string.interval_1_hour,
            R.string.interval_2_hours,
            R.string.interval_3_hours,
            R.string.interval_6_hours,
            R.string.interval_8_hours,
            R.string.interval_1_day,
            R.string.interval_never
        ).forEach { labelRes ->
            // 选项文案与设置主页那一行的当前值**完全相同**（「1 小时」），
            // 靠文本无法区分。区分点是角色：弹层里的选项是 RadioButton，
            // 主页那行的当前值是普通 Text。
            //
            // 必须用未合并树：合并后父节点会吞掉子节点的 role。
            composeTestRule.onNode(
                hasText(str(labelRes)) and hasAnyAncestor(hasRadioButtonRole()),
                useUnmergedTree = true
            ).assertExists()
        }
    }

    @Test
    fun 字体面板应渲染字形样张() {
        val viewModel = viewModel()
        composeTestRule.setContent {
            JiZhiTheme { SettingScreen(viewModel = viewModel) }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(str(R.string.app_font)).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.showFontSheet }
        composeTestRule.waitForIdle()

        // 每个字体选项都渲染一行样张 —— 样张用该字体本身绘制
        composeTestRule.onAllNodesWithText(str(R.string.font_sample_text))[0]
            .assertIsDisplayed()
    }

    @Test
    fun 字体面板应把过长的文件名截断成一行() {
        val shortName = "a.ttf"
        val longName = "字".repeat(40) + ".ttf"
        val prefs = FakeWidgetPreferences()
        runBlocking {
            prefs.addCustomFontPath("/data/fonts/$shortName")
            prefs.addCustomFontPath("/data/fonts/$longName")
        }

        val viewModel = viewModel(prefs)
        composeTestRule.setContent {
            JiZhiTheme { SettingScreen(viewModel = viewModel) }
        }
        composeTestRule.waitUntil(10_000) {
            viewModel.state.value.fontOptions.any { it.isCustom }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText(str(R.string.app_font)).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.showFontSheet }
        composeTestRule.waitForIdle()

        // 文件名只有一行 —— 不截断的话，长名字会折行把弹层撑开
        val shortBounds = composeTestRule.onNodeWithText(shortName).getUnclippedBoundsInRoot()
        val longBounds = composeTestRule.onNodeWithText(longName).getUnclippedBoundsInRoot()
        val shortHeight = shortBounds.bottom - shortBounds.top
        val longHeight = longBounds.bottom - longBounds.top

        assertTrue(
            "长文件名应与短文件名一样只占一行（实际 $longHeight vs $shortHeight）",
            longHeight <= shortHeight * 1.1f
        )
    }

    @Test
    fun 关于行应可进入关于页() {
        val viewModel = viewModel()
        var aboutClicked = false

        composeTestRule.setContent {
            JiZhiTheme {
                SettingScreen(
                    viewModel = viewModel,
                    onNavigateToAbout = { aboutClicked = true }
                )
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
        composeTestRule.waitForIdle()

        scrollToText(str(R.string.about_app_title))
        composeTestRule.onNodeWithText(str(R.string.about_app_title)).assertIsDisplayed()

        composeTestRule.onNodeWithText(str(R.string.about_app_title)).performClick()
        composeTestRule.waitForIdle()
        assertTrue("点击「关于」行应触发导航", aboutClicked)
    }

    @Test
    fun 内联控件应可交互() {
        val viewModel = viewModel()

        composeTestRule.setContent {
            JiZhiTheme {
                SettingScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
        composeTestRule.waitForIdle()

        // 亮暗模式：内联分段按钮 —— 点另一个模式应立即改变状态
        val target = if (viewModel.state.value.themeMode == ThemeMode.DARK) {
            ThemeMode.LIGHT
        } else {
            ThemeMode.DARK
        }
        val targetLabel = when (target) {
            ThemeMode.LIGHT -> str(R.string.theme_mode_light)
            ThemeMode.DARK -> str(R.string.theme_mode_dark)
            ThemeMode.SYSTEM -> str(R.string.theme_mode_follow_system)
        }
        composeTestRule.onNodeWithText(targetLabel).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.themeMode == target }
        composeTestRule.waitForIdle()

        // 诗词换行：内联单选列表 —— 点「智能标点」应改变状态
        composeTestRule.onNodeWithText(str(R.string.line_break_auto)).performClick()
        composeTestRule.waitUntil(5_000) {
            viewModel.state.value.selectedLineBreakMode == LineBreakMode.AUTO_PUNCTUATION.value
        }
        composeTestRule.waitForIdle()

        // 语言：内联分段按钮 —— 断言可点。
        //
        // 这里**不能**用 composeTestRule.waitUntil 等状态：切语言会 emit
        // RecreateActivity，instrumented 环境里 Activity 真的被重建，
        // compose 框架随之失去 idling，waitUntil 必然超时 —— 与断言值无关。
        // 状态侧的验证放在 SettingViewModelTest（无 Activity 可重建）。
        scrollToText(str(R.string.language_setting))
        composeTestRule.onNodeWithText(str(R.string.language_chinese)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.language_chinese)).performClick()
    }

    @Test
    fun 切换亮暗模式会更新主题管理器() {
        val viewModel = viewModel()
        val before = ThemeManager.config.value.mode

        composeTestRule.setContent {
            JiZhiTheme {
                SettingScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        // 选一个与当前不同的模式 —— 亮暗模式是行内分段按钮，直接点目标那一段
        val target = if (before == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        val optionText = when (target) {
            ThemeMode.LIGHT -> str(R.string.theme_mode_light)
            ThemeMode.DARK -> str(R.string.theme_mode_dark)
            ThemeMode.SYSTEM -> str(R.string.theme_mode_follow_system)
        }
        composeTestRule.onNodeWithText(optionText).performClick()
        composeTestRule.waitUntil(5_000) { ThemeManager.config.value.mode == target }
        composeTestRule.waitForIdle()

        assertEquals(target, ThemeManager.config.value.mode)
    }

    @Test
    fun 切换配色主题会更新主题管理器() {
        val viewModel = viewModel()

        composeTestRule.setContent {
            JiZhiTheme {
                SettingScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        // 打开配色主题弹窗
        composeTestRule.onNodeWithText(str(R.string.theme_palette)).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.showThemePaletteSheet }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        // 选「朱砂」
        composeTestRule.onNodeWithText(str(R.string.theme_palette_zhuansha)).performClick()
        composeTestRule.waitUntil(5_000) {
            ThemeManager.config.value.palette == PaletteId.ZHUANSHA
        }
        // v2 测试 API 用 StandardTestDispatcher：状态到了不等于界面已重绘，
        // 显式推进到空闲，确保合成与布局都已完成再断言
        composeTestRule.waitForIdle()

        assertEquals(PaletteId.ZHUANSHA, ThemeManager.config.value.palette)
    }

/**
 * 匹配带「单选按钮」角色的节点
 *
 * `hasRole` 在当前 Compose 版本里不存在，而文案本身无法区分
 * 「弹层里的选项」与「设置主页那行的当前值」——两者文字完全相同。
 * 区分点只有角色：选项是 RadioButton，当前行是普通 Text。
 */
private fun hasRadioButtonRole(): SemanticsMatcher =
    SemanticsMatcher("单选按钮角色") { node ->
        node.config.contains(SemanticsProperties.Role) &&
            node.config.get(SemanticsProperties.Role) == Role.RadioButton
    }
}
