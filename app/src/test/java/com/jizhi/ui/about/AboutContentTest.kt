package com.jizhi.ui.about

import android.content.Context
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.jizhi.R
import com.jizhi.core.data.DataConstants
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/**
 * 关于页正文
 *
 * 守住三条契约：
 * - 应用信息（图标、名称、版本）与链接分组都在
 * - 检查更新行按 [UpdateState] 切换副标题与尾部控件
 *
 * 文案断言一律取 `context.getString(...)` —— Robolectric 的默认 locale 不是中文，
 * 写死中文字面量会假失败。
 */
@RunWith(RobolectricTestRunner::class)
// 视口拉长 —— 默认的 320x470dp 屏幕装不下整页，LazyColumn 不会组合屏幕外的行
@Config(sdk = [34], qualifiers = "w411dp-h1200dp")
class AboutContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun str(resId: Int, vararg args: Any): String = context.getString(resId, *args)

    private fun setContent(
        state: AboutState = AboutState(versionName = "1.2.3", buildDate = "2026-12-06")
    ) {
        composeRule.setContent {
            JiZhiTheme {
                AboutContent(state = state, onIntent = {})
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `关于页应展示应用信息与链接`() {
        setContent()

        composeRule.onNodeWithText("1.2.3", substring = true).assertExists()
        composeRule.onNodeWithText(str(R.string.about_learn_more)).assertExists()
        composeRule.onNodeWithText(str(R.string.about_source_code)).assertExists()
        composeRule.onNodeWithText(str(R.string.about_license)).assertExists()
        composeRule.onNodeWithText(str(R.string.about_check_update)).assertExists()
    }

    @Test
    fun `关于页应展示应用名与隐私声明`() {
        setContent()

        composeRule.onNodeWithText(str(R.string.app_name)).assertExists()
        composeRule.onNodeWithText(str(R.string.about_privacy_statement)).assertExists()
    }

    @Test
    fun `隐私声明应钉在页面底部且水平居中`() {
        setContent()

        val rootBounds = composeRule.onRoot().getUnclippedBoundsInRoot()
        val textBounds = composeRule
            .onNodeWithText(str(R.string.about_privacy_statement), useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        // 水平居中：文字落在页面中线上。
        // 左对齐时节点宽度收成文字本身宽，中心会明显偏左。
        val rootCenter = (rootBounds.left + rootBounds.right) / 2
        val textCenter = (textBounds.left + textBounds.right) / 2
        assertTrue(
            "隐私声明应水平居中（实得中心 $textCenter，页面中心 $rootCenter）",
            abs((textCenter - rootCenter).value) < 1f
        )

        // 贴底：文字下沿离页面底边只剩一小段内边距
        assertTrue(
            "隐私声明应贴近页面底部（实得下沿 ${textBounds.bottom}，页面底边 ${rootBounds.bottom}）",
            rootBounds.bottom - textBounds.bottom < 32.dp
        )
    }

    @Test
    fun `检查更新_有可用更新时应展示新版本提示与下载按钮`() {
        setContent(
            AboutState(
                versionName = "1.2.3",
                buildDate = "2026-12-06",
                updateState = UpdateState.Available("9.9.9", "https://example.com/app.apk")
            )
        )

        composeRule.onNodeWithText(str(R.string.check_update_new_version, "9.9.9")).assertExists()
        composeRule.onNodeWithText(str(R.string.update_download)).assertExists()
    }

    @Test
    fun `检查更新_已是最新时应展示最新提示`() {
        setContent(
            AboutState(
                versionName = "1.2.3",
                buildDate = "2026-12-06",
                updateState = UpdateState.Latest("1.2.3")
            )
        )

        composeRule.onNodeWithText(str(R.string.check_update_latest)).assertExists()
    }

    @Test
    fun `检查更新_正在检查时应展示检查中提示`() {
        setContent(
            AboutState(
                versionName = "1.2.3",
                buildDate = "2026-12-06",
                updateState = UpdateState.Checking
            )
        )

        composeRule.onNodeWithText(str(R.string.check_update_checking)).assertExists()
    }

    @Test
    fun `检查更新_失败时应展示失败提示`() {
        setContent(
            AboutState(
                versionName = "1.2.3",
                buildDate = "2026-12-06",
                updateState = UpdateState.Failed("boom")
            )
        )

        composeRule.onNodeWithText(str(R.string.check_update_failed)).assertExists()
    }

    @Test
    fun `检查更新行整行可点以重新检查`() {
        var intent: AboutIntent? = null
        composeRule.setContent {
            JiZhiTheme {
                AboutContent(
                    state = AboutState(versionName = "1.2.3", buildDate = "2026-12-06"),
                    onIntent = { intent = it }
                )
            }
        }
        composeRule.waitForIdle()

        // 整行可点 = 重新检查。
        // 之前这一行只有尾部的小图标可点，且有新版时无法再检查 ——
        // 那是把整行点击丢掉之后的功能回退。
        composeRule.onNodeWithText(str(R.string.about_check_update)).performClick()
        composeRule.waitForIdle()

        assertTrue("点击「检查更新」行应派发检查意图", intent is AboutIntent.CheckUpdate)
    }

    @Test
    fun `点下载按钮不应连带触发检查更新`() {
        val intents = mutableListOf<AboutIntent>()
        composeRule.setContent {
            JiZhiTheme {
                AboutContent(
                    state = AboutState(
                        versionName = "1.2.3",
                        buildDate = "2026-12-06",
                        updateState = UpdateState.Available("9.9.9", "https://example.com/app.apk")
                    ),
                    onIntent = { intents.add(it) }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(str(R.string.update_download)).performClick()
        composeRule.waitForIdle()

        // 尾部的「下载」按钮会消费掉指针事件，
        // 不能连带触发整行的「重新检查」—— 否则点下载会同时发起一次网络请求。
        assertTrue("应派发打开下载链接的意图", intents.any { it is AboutIntent.OpenUrl })
        assertTrue(
            "点下载不应触发检查更新，实际派发：$intents",
            intents.none { it is AboutIntent.CheckUpdate }
        )
    }

    @Test
    fun `三个链接行应各自派发对应的外链意图`() {
        val intents = mutableListOf<AboutIntent>()
        composeRule.setContent {
            JiZhiTheme {
                AboutContent(
                    state = AboutState(versionName = "1.2.3", buildDate = "2026-12-06"),
                    onIntent = { intents.add(it) }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(str(R.string.about_learn_more)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(str(R.string.about_source_code)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(str(R.string.about_license)).performClick()
        composeRule.waitForIdle()

        val urls = intents.filterIsInstance<AboutIntent.OpenUrl>().map { it.url }
        assertEquals("三个链接应各派发一次", 3, urls.size)
        assertTrue(
            "介绍页链接应为 GITHUB_PAGES_URL，实际：$urls",
            urls.any { it == DataConstants.GITHUB_PAGES_URL }
        )
        assertTrue(
            "源码链接应为 GITHUB_REPO_URL，实际：$urls",
            urls.any { it == DataConstants.GITHUB_REPO_URL }
        )
        assertTrue(
            "许可链接应为 GITHUB_LICENSE_URL，实际：$urls",
            urls.any { it == DataConstants.GITHUB_LICENSE_URL }
        )
    }
}
