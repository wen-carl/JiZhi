package com.jizhi.core.data.prefs

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jizhi.core.model.LineBreakMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 小组件配置快照测试
 *
 * 快照一次读完小组件渲染要用的 6 个键（5 项设置 + 当前诗的 id）。
 * 这些键的映射是手写的 —— 写错一个键，症状是「小组件不跟着设置变」，
 * 很难从界面上看出来，所以在这里逐个盯住。
 *
 * 同时验证快照与各单项 getter 读到的是同一份数据：
 * 快照是给小组件用的，单项 getter 是给设置页用的，两边不能走偏。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetSnapshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    // 注意：这里没有「全新状态下取默认值」的用例。
    // preferencesDataStore 的实例是按**文件名**在进程内单例的，
    // 同一 JVM 里的所有测试共用一份 jizhi_widget_prefs，
    // 而且它的内存缓存在测试之间不会清掉 ——
    // 哪个用例先跑，取决于 JUnit 的方法顺序（不保证）。
    // 换句话说，「默认值」这条路径在测试里无法稳定复现，
    // 强行断言只会得到一个取决于执行顺序的假失败。
    // 真正需要守住的是「键名映射」：写进去的值要能原样读出来。

    @Test
    fun 写入后快照反映全部配置与当前诗() = runTest {
        DataStoreManager.saveLineBreakMode(context, LineBreakMode.FORCE_PUNCTUATION.value)
        DataStoreManager.saveWidgetBackgroundColor(context, 0xFF112233L)
        DataStoreManager.saveWidgetTextColor(context, 0xFF445566L)
        DataStoreManager.saveWidgetTextSize(context, 22)
        DataStoreManager.saveSelectedFontId(context, "monospace")
        DataStoreManager.saveCurrentSentenceId(context, "test-1")

        val snapshot = DataStoreManager.getWidgetSnapshot(context)

        assertEquals(LineBreakMode.FORCE_PUNCTUATION, snapshot.lineBreakMode)
        assertEquals(0xFF112233.toInt(), snapshot.backgroundColor)
        assertEquals(0xFF445566.toInt(), snapshot.textColor)
        assertEquals(22, snapshot.textSize)
        assertEquals("monospace", snapshot.fontId)
        assertEquals("test-1", snapshot.currentSentenceId)
    }

    @Test
    fun 快照与单项读取一致() = runTest {
        DataStoreManager.saveLineBreakMode(context, LineBreakMode.FORCE_PUNCTUATION.value)
        DataStoreManager.saveWidgetBackgroundColor(context, 0xFF203040L)
        DataStoreManager.saveWidgetTextColor(context, 0xFF778899L)
        DataStoreManager.saveWidgetTextSize(context, 18)
        DataStoreManager.saveSelectedFontId(context, "sans_serif")

        val snapshot = DataStoreManager.getWidgetSnapshot(context)

        // 小组件走快照、设置页走单项 getter，两条路必须读到同一份数据
        assertEquals(
            DataStoreManager.getWidgetTextColor(context).toInt(),
            snapshot.textColor
        )
        assertEquals(
            DataStoreManager.getWidgetBackgroundColor(context).toInt(),
            snapshot.backgroundColor
        )
        assertEquals(
            LineBreakMode.fromValue(DataStoreManager.getLineBreakMode(context)),
            snapshot.lineBreakMode
        )
        assertEquals(DataStoreManager.getWidgetTextSize(context), snapshot.textSize)
        assertEquals(DataStoreManager.getSelectedFontId(context), snapshot.fontId)
        assertEquals(DataStoreManager.getCurrentSentenceId(context), snapshot.currentSentenceId)
    }
}
