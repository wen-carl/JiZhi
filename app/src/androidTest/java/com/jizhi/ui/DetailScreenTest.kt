package com.jizhi.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import com.jizhi.ui.detail.DetailScreen
import com.jizhi.ui.detail.DetailViewModel
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 详情页 UI 测试
 */
@RunWith(AndroidJUnit4::class)
class DetailScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun 展示标题作者与全文() {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val viewModel = DetailViewModel(
            repository,
            WidgetCache(context),
            WidgetPreferences(context)
        )

        composeTestRule.setContent {
            JiZhiTheme {
                DetailScreen(
                    viewModel = viewModel,
                    sentenceId = "test-1"
                )
            }
        }

        composeTestRule.onNodeWithText("《好事近·帘外五更风》").assertExists()
        composeTestRule.onNodeWithText("【清代】纳兰性德").assertExists()
    }
}
