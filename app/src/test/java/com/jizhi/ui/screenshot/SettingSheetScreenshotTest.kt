package com.jizhi.ui.screenshot

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.jizhi.R
import com.jizhi.core.model.FontOptions
import com.jizhi.ui.setting.ColorAndFontSheets
import com.jizhi.ui.setting.SettingSheets
import com.jizhi.ui.setting.SettingState
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 配色弹层与字体弹层的视觉回归基线
 *
 * 这两个弹层是 `ModalBottomSheet`，它是独立的 Dialog 窗口，
 * **不在 `composeRule.onRoot()` 的组合树里** —— 用 `onRoot().captureRoboImage()`
 * 只会拍到底下一片空底色，弹层整个丢失。
 *
 * 所以这里用 [captureScreenRoboImage]：它走 Espresso 的 roots oracle 把屏幕上所有窗口
 * （Activity 窗口 + Dialog 窗口）按 z 序合成一张图，拍出来的就是用户真正看到的完整弹层 ——
 * 带 scrim、带圆角上沿、带拖拽柄。
 *
 * 弹层底下的活动窗口铺了一层 `MaterialTheme.colorScheme.background`，
 * 否则 scrim 叠在黑底/白底上看不出压暗效果。
 *
 * 基线图在 app/src/test/screenshots/ 下，随代码一起提交（门禁的期望值）。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class SettingSheetScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    /**
     * 配色弹层 —— 亮色
     *
     * 八行（跟随壁纸 + 六套传统色 + 自定义）与底部的「编辑自定义」入口全部可见；
     * 六套传统色各带一个种子色块，跟随壁纸与自定义两行留空位。
     */
    @Test
    fun 配色弹层_亮色() {
        renderPaletteSheet()
        captureScreenRoboImage("src/test/screenshots/palette_sheet_light.png")
    }

    /**
     * 配色弹层 —— 暗色
     */
    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 配色弹层_暗色() {
        renderPaletteSheet()
        captureScreenRoboImage("src/test/screenshots/palette_sheet_dark.png")
    }

    /**
     * 字体弹层 —— 亮色
     *
     * 四个系统字体行 + 「添加自定义字体」入口全部可见。
     *
     * 注意：样张文案是纯中文（「永和九年」），而 Robolectric 的 android-all jar 里
     * 只有一套 CJK 回退字体 —— 所以 default / sans-serif / serif 三行的样张在这张图里
     * **像素完全相同**，只有 monospace 行有可见差别。样张字体是否真的生效，
     * 这张基线盯不住，得靠真机看。
     */
    @Test
    fun 字体弹层_亮色() {
        renderFontSheet()
        captureScreenRoboImage("src/test/screenshots/font_sheet_light.png")
    }

    /**
     * 字体弹层 —— 暗色
     */
    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 字体弹层_暗色() {
        renderFontSheet()
        captureScreenRoboImage("src/test/screenshots/font_sheet_dark.png")
    }

    /**
     * 渲染配色弹层并把它拖到完全展开
     *
     * 内容约 630dp，高于半屏（445dp），Material3 因此给了 PartiallyExpanded 锚点，
     * 弹层一打开停在半屏 —— 屏幕外还压着「自定义」行与「编辑自定义」行。
     * 那是真实行为（用户上滑即可看到），但基线要盯的是整张弹层，所以先拖上去。
     */
    private fun renderPaletteSheet() {
        composeRule.setContent {
            JiZhiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SettingSheets(
                        state = SettingState.initial(versionName = "1.2.3").copy(showThemePaletteSheet = true),
                        onIntent = {},
                        onNavigateToCustomTheme = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        expandSheet(R.string.select_theme_palette)
    }

    /**
     * 渲染字体弹层
     *
     * 内容约 350dp，低于半屏，没有 PartiallyExpanded 锚点，一打开就是完全展开的。
     */
    private fun renderFontSheet() {
        composeRule.setContent {
            JiZhiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ColorAndFontSheets(
                        state = SettingState.initial(versionName = "1.2.3").copy(
                            showFontSheet = true,
                            selectedFontId = DEFAULT_FONT_ID,
                            fontOptions = FontOptions.systemFonts
                        ),
                        onIntent = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    /**
     * 从标题处把弹层往上拖到完全展开
     *
     * 拖拽手势挂在弹层根节点上，标题是它的子节点，指针事件会冒泡上去，
     * 所以在标题上起手就够 —— 不必给生产代码加 testTag。
     */
    private fun expandSheet(titleResId: Int) {
        val title = composeRule.activity.getString(titleResId)
        composeRule.onNodeWithText(title).performTouchInput {
            down(center)
            moveTo(center.copy(y = center.y - SHEET_DRAG_PX), delayMillis = DRAG_STEP_MS)
            up()
        }
        composeRule.waitForIdle()
    }
}

/** 字体弹层里默认选中的字体 id（与 SettingState 的默认值一致） */
private const val DEFAULT_FONT_ID = "serif"

/** 上滑距离：远大于 positionalThreshold（56dp），确保一次甩到 Expanded 锚点 */
private const val SHEET_DRAG_PX = 800f

/** 单步拖拽的时长：给 fling 一个明确的、非无穷大的速度 */
private const val DRAG_STEP_MS = 16L
