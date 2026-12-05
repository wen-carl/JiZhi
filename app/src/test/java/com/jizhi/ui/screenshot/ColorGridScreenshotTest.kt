package com.jizhi.ui.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.jizhi.ui.customtheme.ColorGrid
import com.jizhi.ui.customtheme.HsvPicker
import com.jizhi.ui.customtheme.RgbEditor
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 取色器视觉回归
 *
 * 色盘里有 48 个 Material 基础色 + 34 个中国传统色（带中英文名），
 * 还要分别覆盖亮色与暗色两套主题 —— 这类纯视觉的东西，
 * 靠人眼看 diff 既慢又不可靠，交给基线图对比。
 *
 * 基线图在 app/src/test/screenshots/ 下，随代码一起提交。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ColorGridScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 色盘_亮色() {
        composeRule.setContent {
            JiZhiTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    ColorGrid(selected = 0, onSelect = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/color_grid_light.png")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 色盘_暗色() {
        composeRule.setContent {
            JiZhiTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    ColorGrid(selected = 0, onSelect = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/color_grid_dark.png")
    }

    @Test
    fun 亮度取色器_亮色() {
        composeRule.setContent {
            JiZhiTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    HsvPicker(initial = 0xFF3F51B5.toInt(), onColorChanged = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/hsv_picker_light.png")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun 亮度取色器_暗色() {
        composeRule.setContent {
            JiZhiTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    HsvPicker(initial = 0xFF3F51B5.toInt(), onColorChanged = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/hsv_picker_dark.png")
    }

    @Test
    fun RGB编辑器_亮色() {
        composeRule.setContent {
            JiZhiTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    RgbEditor(initial = 0xFF3F51B5.toInt(), onColorChanged = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/rgb_editor_light.png")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun RGB编辑器_暗色() {
        composeRule.setContent {
            JiZhiTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    RgbEditor(initial = 0xFF3F51B5.toInt(), onColorChanged = {})
                }
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/rgb_editor_dark.png")
    }
}
