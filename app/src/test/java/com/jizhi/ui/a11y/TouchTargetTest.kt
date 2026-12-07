package com.jizhi.ui.a11y

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jizhi.ui.customtheme.ColorGrid
import com.jizhi.ui.theme.JiZhiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * 触摸目标尺寸测试
 *
 * 无障碍要求可点击元素的触摸目标不小于 48dp。
 *
 * 这里量的是**可点击节点自身的尺寸**，而不是命中区 ——
 * 命中区在触摸输入层会被扩展（实测：视觉 36dp 的按钮，
 * 在视觉边缘外 4dp 处点击仍然命中）。
 * 节点本身太小，就意味着扩展出来的命中区会和相邻元素重叠，容易误触。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class TouchTargetTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 色块的可点击区域不小于48dp() {
        var density = 1f
        composeRule.setContent {
            density = LocalDensity.current.density
            JiZhiTheme {
                ColorGrid(selected = 0, onSelect = {})
            }
        }

        val minTargetPx = (48 * density).toInt()
        val swatches = composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()

        assertTrue("没找到色块", swatches.isNotEmpty())
        swatches.forEach { node ->
            assertTrue(
                "色块可点击区域 ${node.size} 小于 48dp（${minTargetPx}px）",
                minOf(node.size.width, node.size.height) >= minTargetPx
            )
        }
    }
}
