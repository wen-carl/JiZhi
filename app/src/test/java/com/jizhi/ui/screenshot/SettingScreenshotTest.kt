package com.jizhi.ui.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.ui.about.AboutContent
import com.jizhi.ui.about.AboutState
import com.jizhi.ui.setting.SettingContent
import com.jizhi.ui.setting.SettingState
import com.jizhi.ui.theme.JiZhiTheme
import com.jizhi.ui.theme.ThemeConfig
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 设置页与关于页的视觉回归基线
 *
 * 这两页是设置页重设计里改动最大的部分：九项打平为一页、卡片靠 1dp 描边与背景分层、
 * 组标题与行高都有统一规格。这类「差 2dp 就变味」的东西靠人眼 review diff 不可靠，
 * 交给基线图对比。
 *
 * 另外，6 套中国传统色各配亮/暗共 12 种组合，在设置页与关于页上各走一遍（24 张）——
 * 配色是 tonal 算法从种子色派生的，同一套种子在亮暗下的层次是否还分得开，
 * 只能出图看。
 *
 * 基线图在 app/src/test/screenshots/ 下，随代码一起提交（门禁的期望值）。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class SettingScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    /**
     * 设置主页 —— 亮色
     */
    @Test
    fun 设置主页_亮色() {
        render {
            SettingContent(
                state = SettingState.initial(versionName = "1.2.3"),
                onIntent = {},
                onNavigateToAbout = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/setting_home_light.png")
    }

    /**
     * 设置主页 —— 暗色
     */
    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 设置主页_暗色() {
        render {
            SettingContent(
                state = SettingState.initial(versionName = "1.2.3"),
                onIntent = {},
                onNavigateToAbout = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/setting_home_dark.png")
    }

    /**
     * 设置主页 —— 滚到底（亮色）
     *
     * 视口只装得下前三组，后面的「数据与语言」「关于」两组没人看过 ——
     * 而「关于几枝」正是设置页里唯一会换页的行，箭头与版本号都在那一行。
     */
    @Test
    fun 设置主页_底部_亮色() {
        renderSettingHome()
        scrollToBottom()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/setting_home_bottom_light.png")
    }

    /**
     * 设置主页 —— 滚到底（暗色）
     */
    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 设置主页_底部_暗色() {
        renderSettingHome()
        scrollToBottom()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/setting_home_bottom_dark.png")
    }

    /**
     * 关于页 —— 亮色
     */
    @Test
    fun 关于页_亮色() {
        render {
            AboutContent(
                state = AboutState(versionName = "1.2.3", buildDate = "2026-12-06"),
                onIntent = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/about_light.png")
    }

    /**
     * 关于页 —— 暗色
     */
    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 关于页_暗色() {
        render {
            AboutContent(
                state = AboutState(versionName = "1.2.3", buildDate = "2026-12-06"),
                onIntent = {}
            )
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/about_dark.png")
    }

    // ---- 六套传统色走查：设置页 ----

    @Test
    fun 配色走查_青花瓷_亮色() = captureSettingPalette(PaletteId.QINGHUA, dark = false)

    @Test
    fun 配色走查_青花瓷_暗色() = captureSettingPalette(PaletteId.QINGHUA, dark = true)

    @Test
    fun 配色走查_胭脂_亮色() = captureSettingPalette(PaletteId.YANZHI, dark = false)

    @Test
    fun 配色走查_胭脂_暗色() = captureSettingPalette(PaletteId.YANZHI, dark = true)

    @Test
    fun 配色走查_朱砂_亮色() = captureSettingPalette(PaletteId.ZHUANSHA, dark = false)

    @Test
    fun 配色走查_朱砂_暗色() = captureSettingPalette(PaletteId.ZHUANSHA, dark = true)

    @Test
    fun 配色走查_竹青_亮色() = captureSettingPalette(PaletteId.ZHUQING, dark = false)

    @Test
    fun 配色走查_竹青_暗色() = captureSettingPalette(PaletteId.ZHUQING, dark = true)

    @Test
    fun 配色走查_敦煌_亮色() = captureSettingPalette(PaletteId.DUNHUANG, dark = false)

    @Test
    fun 配色走查_敦煌_暗色() = captureSettingPalette(PaletteId.DUNHUANG, dark = true)

    @Test
    fun 配色走查_秋香_亮色() = captureSettingPalette(PaletteId.QIUXIANG, dark = false)

    @Test
    fun 配色走查_秋香_暗色() = captureSettingPalette(PaletteId.QIUXIANG, dark = true)

    /**
     * 渲染设置页并出图
     *
     * 状态里的 themePalette 必须跟着配色一起改，否则「配色主题」行会显示
     * 「跟随壁纸」却配着竹青的色块 —— 真实 App 里不可能出现的状态，
     * 走查图就变成误导。
     */
    private fun captureSettingPalette(palette: PaletteId, dark: Boolean) {
        render(themeConfig = paletteThemeConfig(palette, dark)) {
            SettingContent(
                state = SettingState.initial(versionName = "1.2.3").copy(themePalette = palette),
                onIntent = {},
                onNavigateToAbout = {}
            )
        }
        composeRule.onRoot().captureRoboImage(paletteImagePath(palette, dark, "setting"))
    }

    /**
     * 渲染设置页
     */
    private fun render(themeConfig: ThemeConfig = ThemeConfig.DEFAULT, content: @Composable () -> Unit) {
        composeRule.setContent {
            JiZhiTheme(themeConfig = themeConfig) {
                PageBackground { content() }
            }
        }
        composeRule.waitForIdle()
    }

    /**
     * 渲染设置主页
     */
    private fun renderSettingHome() {
        render {
            SettingContent(
                state = SettingState.initial(versionName = "1.2.3"),
                onIntent = {},
                onNavigateToAbout = {}
            )
        }
    }

    /**
     * 滚到列表底部
     *
     * 按滚动语义找列表即可 —— 设置页只有一个可滚动列表，
     * 不必为了截图给生产代码加 testTag。
     */
    private fun scrollToBottom() {
        composeRule.onNode(hasScrollAction()).performScrollToIndex(LAST_ITEM_INDEX)
        composeRule.waitForIdle()
    }
}

/** 设置主页的最后一个 item —— 「关于几枝」那一组 */
private const val LAST_ITEM_INDEX = 7

/**
 * 关于页的六套传统色走查
 *
 * 单独一个类是因为 detekt 的 TooManyFunctions 按类计函数数（阈值 20）。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class AboutPaletteScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 配色走查_青花瓷_亮色() = captureAboutPalette(PaletteId.QINGHUA, dark = false)

    @Test
    fun 配色走查_青花瓷_暗色() = captureAboutPalette(PaletteId.QINGHUA, dark = true)

    @Test
    fun 配色走查_胭脂_亮色() = captureAboutPalette(PaletteId.YANZHI, dark = false)

    @Test
    fun 配色走查_胭脂_暗色() = captureAboutPalette(PaletteId.YANZHI, dark = true)

    @Test
    fun 配色走查_朱砂_亮色() = captureAboutPalette(PaletteId.ZHUANSHA, dark = false)

    @Test
    fun 配色走查_朱砂_暗色() = captureAboutPalette(PaletteId.ZHUANSHA, dark = true)

    @Test
    fun 配色走查_竹青_亮色() = captureAboutPalette(PaletteId.ZHUQING, dark = false)

    @Test
    fun 配色走查_竹青_暗色() = captureAboutPalette(PaletteId.ZHUQING, dark = true)

    @Test
    fun 配色走查_敦煌_亮色() = captureAboutPalette(PaletteId.DUNHUANG, dark = false)

    @Test
    fun 配色走查_敦煌_暗色() = captureAboutPalette(PaletteId.DUNHUANG, dark = true)

    @Test
    fun 配色走查_秋香_亮色() = captureAboutPalette(PaletteId.QIUXIANG, dark = false)

    @Test
    fun 配色走查_秋香_暗色() = captureAboutPalette(PaletteId.QIUXIANG, dark = true)

    /**
     * 渲染关于页并出图
     */
    private fun captureAboutPalette(palette: PaletteId, dark: Boolean) {
        composeRule.setContent {
            JiZhiTheme(themeConfig = paletteThemeConfig(palette, dark)) {
                PageBackground {
                    AboutContent(
                        state = AboutState(versionName = "1.2.3", buildDate = "2026-12-06"),
                        onIntent = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(paletteImagePath(palette, dark, "about"))
    }
}

/**
 * 页面底色
 *
 * 设置页/关于页的正文是透明的，底色由外层 Scaffold 给。
 * 截图时直接渲染正文，不铺底色的话暗色主题下整张图是白底，卡片全糊了。
 */
@Composable
private fun PageBackground(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        content()
    }
}

/**
 * 传统色预设的主题配置
 */
private fun paletteThemeConfig(palette: PaletteId, dark: Boolean): ThemeConfig = ThemeConfig(
    mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT,
    palette = palette
)

/**
 * 走查图的输出路径
 */
private fun paletteImagePath(palette: PaletteId, dark: Boolean, page: String): String {
    val mode = if (dark) "dark" else "light"
    return "src/test/screenshots/palette_${palette.value}_${mode}_$page.png"
}
