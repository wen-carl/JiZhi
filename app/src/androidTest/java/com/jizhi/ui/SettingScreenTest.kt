package com.jizhi.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jizhi.R
import com.jizhi.core.data.db.JiZhiDatabase
import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.core.data.repo.HistoryCleaner
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.ui.setting.SettingScreen
import com.jizhi.ui.setting.SettingViewModel
import com.jizhi.ui.theme.JiZhiTheme
import com.jizhi.ui.theme.ThemeManager
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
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

    private fun viewModel() = SettingViewModel(
        context = context,
        widgetPreferences = DefaultWidgetPreferences(context),
        historyCleaner = HistoryCleaner(database.sentenceDao(), Dispatchers.IO)
    )

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun 外观分组可见亮暗模式与配色主题() {
        val viewModel = viewModel()

        composeTestRule.setContent {
            JiZhiTheme {
                SettingScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(10_000) { viewModel.state.value.fontOptions.isNotEmpty() }

        composeTestRule.onNodeWithText(str(R.string.appearance)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.theme_mode)).assertIsDisplayed()
        composeTestRule.onNodeWithText(str(R.string.theme_palette)).assertIsDisplayed()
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

        // 打开亮暗模式弹窗
        composeTestRule.onNodeWithText(str(R.string.theme_mode)).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.showThemeModeSheet }

        // 选一个与当前不同的模式
        val target = if (before == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        composeTestRule.onNodeWithText(str(R.string.theme_mode)).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.showThemeModeSheet }

        val optionText = when (target) {
            ThemeMode.LIGHT -> str(R.string.theme_mode_light)
            ThemeMode.DARK -> str(R.string.theme_mode_dark)
            ThemeMode.SYSTEM -> str(R.string.theme_mode_follow_system)
        }
        composeTestRule.onNodeWithText(optionText).performClick()
        composeTestRule.waitUntil(5_000) { ThemeManager.config.value.mode == target }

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

        // 打开配色主题弹窗
        composeTestRule.onNodeWithText(str(R.string.theme_palette)).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.showThemePaletteSheet }

        // 选「朱砂」
        composeTestRule.onNodeWithText(str(R.string.theme_palette)).performClick()
        composeTestRule.waitUntil(5_000) { viewModel.state.value.showThemePaletteSheet }

        composeTestRule.onNodeWithText(str(R.string.theme_palette_zhuansha)).performClick()
        composeTestRule.waitUntil(5_000) {
            ThemeManager.config.value.palette == PaletteId.ZHUANSHA
        }

        assertEquals(PaletteId.ZHUANSHA, ThemeManager.config.value.palette)
    }
}
