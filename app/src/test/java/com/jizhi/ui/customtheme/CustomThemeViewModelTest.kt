package com.jizhi.ui.customtheme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jizhi.core.model.ThemeSeeds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 自定义主题 ViewModel 单元测试
 *
 * 只覆盖纯归约函数：种子色、编辑槽位、预览色与「已保存」标记的迁移。
 * 主题管理器（[com.jizhi.ui.theme.ThemeManager]）是全局单例，
 * 它的落盘与预览不属于状态机，因此不在这里断言。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CustomThemeViewModelTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val persistedSeeds = ThemeSeeds(
        primary = 0xFF111111.toInt(),
        secondary = 0xFF222222.toInt(),
        tertiary = 0xFF333333.toInt(),
        background = 0xFF444444.toInt()
    )

    private fun viewModel() = CustomThemeViewModel(context = context)

    @Test
    fun `归约函数把预览颜色落到种子色上`() {
        val vm = viewModel()
        val before = CustomThemeState(seeds = persistedSeeds)
        val color = 0xFFAABBCC.toInt()

        val next = vm.reduce(before, CustomThemeIntent.PreviewColor(ThemeSlot.PRIMARY, color))

        assertEquals("主色应被替换", color, next.seeds.primary)
        assertEquals("其余种子色不受影响", persistedSeeds.secondary, next.seeds.secondary)
        assertEquals("预览色应记下", color, next.previewColor)
    }

    @Test
    fun `归约函数在保存之后才标记已保存`() {
        val vm = viewModel()
        val before = CustomThemeState(
            seeds = persistedSeeds,
            editingSlot = ThemeSlot.PRIMARY,
            previewColor = 0xFFAABBCC.toInt()
        )

        // 保存意图本身不改状态 —— 主题管理器写完之后才由内部意图翻转
        assertEquals(
            "保存意图本身不应改状态",
            before,
            vm.reduce(before, CustomThemeIntent.Save)
        )

        val after = vm.reduce(before, CustomThemeIntent.Saved)
        assertTrue("保存之后应标记已保存", after.saved)
        assertNull("保存之后应退出编辑", after.editingSlot)
        assertNull("保存之后应清掉预览色", after.previewColor)
    }

    @Test
    fun `归约函数在取消时回滚到已持久化的种子色`() {
        val vm = viewModel()
        val before = CustomThemeState(
            seeds = persistedSeeds.copy(primary = 0xFF999999.toInt()),
            editingSlot = ThemeSlot.PRIMARY,
            previewColor = 0xFF999999.toInt()
        )

        val next = vm.reduce(before, CustomThemeIntent.Cancel(persistedSeeds))

        assertEquals("应回滚到已持久化的种子色", persistedSeeds, next.seeds)
        assertNull("取消后应退出编辑", next.editingSlot)
        assertNull("取消后应清掉预览色", next.previewColor)
        assertFalse("取消不等于保存", next.saved)
    }
}
