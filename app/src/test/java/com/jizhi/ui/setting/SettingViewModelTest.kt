package com.jizhi.ui.setting

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jizhi.LocaleManager
import com.jizhi.core.data.db.JiZhiDatabase
import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.data.prefs.DEFAULT_HISTORY_KEEP_COUNT
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.repo.HistoryCleaner
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.core.model.ThemeSeeds
import com.jizhi.testing.FakeWidgetPreferences
import com.jizhi.ui.theme.ThemeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 设置页 ViewModel 单元测试
 *
 * 重点验证三条链路：
 * - 初始状态与持久化读回
 * - 主题模式 → [ThemeManager] → 全局生效
 * - 更新间隔 / 历史保留条数 → 落盘
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SettingTestApplication::class)
class SettingViewModelTest {

    companion object {
        /**
         * 启动时的异步主题加载只需等一次
         *
         * 等过之后本测试类不会再有新的加载（用的是 [SettingTestApplication]），
         * 所以这个标记在整个类里共享。
         */
        @Volatile
        private var themeLoadSettled = false
    }

    private val testDispatcher = StandardTestDispatcher()
    private val preferences = FakeWidgetPreferences()
    private val context: Context = ApplicationProvider.getApplicationContext()

    /**
     * 持有 ViewModel，以便在用例结束时真正地清理它
     *
     * ViewModel 的 init 里订阅了一次「永不结束」的换行模式流。
     * 不清理的话，这个订阅会跨用例泄漏 —— 它恢复时读 Dispatchers.Main，
     * 与下一个用例的 Dispatchers.setMain 撞车，
     * kotlinx-coroutines-test 会直接抛并发异常。
     *
     * ViewModelStore.clear() 会触发 onCleared() → 取消 viewModelScope
     * → 订阅随之终止，竞态从根上消失，不需要任何重试或等待。
     */
    private val viewModelStore = ViewModelStore()

    // 用内存数据库构造真实的 HistoryCleaner —— 它只依赖 SentenceDao，
    // 内存库足够覆盖「改保留条数 → 裁剪历史」这条路径
    private val database = Room.inMemoryDatabaseBuilder(context, JiZhiDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        // 把用例里没跑完的任务跑完，避免它们落到下一个用例的调度器上
        testDispatcher.scheduler.advanceUntilIdle()
        database.close()
        Dispatchers.resetMain()
    }

    private fun viewModel() = SettingViewModel(
        context = context,
        // 把偏好读写的调度器也换成测试调度器，
        // 否则 withContext(Dispatchers.IO) 会跑在真实线程上，时序不可控
        widgetPreferences = preferences,
        historyCleaner = HistoryCleaner(
            database.sentenceDao(),
            WidgetCache(context),
            Dispatchers.IO
        )
    ).also { viewModelStore.put("vm", it) }

    /**
     * 等状态满足条件
     *
     * DataStore 的落盘 / 读取跑在真实 IO 上，回调要靠测试调度器才能继续推进。
     * 这里在等的时候自己把调度器转起来 —— 否则排队的任务没人跑，
     * 状态永远等不到（用例只会报一个看不出所以然的超时）。
     */
    private suspend fun awaitState(
        vm: SettingViewModel,
        predicate: (SettingState) -> Boolean
    ): SettingState {
        val deadline = System.nanoTime() + 10_000_000_000L
        while (true) {
            val current = vm.state.value
            if (predicate(current)) return current
            if (System.nanoTime() > deadline) {
                throw AssertionError("等待状态超时，当前状态：$current")
            }
            testDispatcher.scheduler.advanceUntilIdle()
            withContext(Dispatchers.IO) { delay(5) }
        }
    }

    /**
     * 等「启动时那次异步主题加载」落地
     *
     * 真机的 Application.onCreate 会调 [ThemeManager.load]：它读完 DataStore 后把内存里的
     * 主题覆盖回持久化值。若它恰好落在断言附近，「切换主题」这条断言就不稳定。
     *
     * 做法：先给内存配置打一个带独特种子色的哨兵 —— 那次加载落地时必然把它覆盖成
     * DataStore 里的持久化配置，于是「配置不再是哨兵」就成了「加载已落地」的信号。
     * 本测试类用的是 [SettingTestApplication]，不会再触发新的加载，所以只需等一次。
     */
    private suspend fun awaitThemeLoadSettled() {
        if (themeLoadSettled) return
        val sentinel = ThemeManager.current.copy(
            customSeeds = ThemeSeeds(primary = 1, secondary = 2, tertiary = 3, background = 4)
        )
        ThemeManager.preview(sentinel)
        withContext(Dispatchers.IO) {
            withTimeoutOrNull(1_000) {
                while (ThemeManager.config.value == sentinel) delay(5)
            }
        }
        themeLoadSettled = true
    }

    @Test
    fun `初始状态是默认设置`() = runTest(testDispatcher) {
        val vm = viewModel()

        val state = vm.state.value
        assertEquals("默认更新间隔为 1 小时", 1f, state.selectedInterval, 0f)
        assertEquals(DEFAULT_HISTORY_KEEP_COUNT, state.historyKeepCount)
        assertEquals(ThemeMode.SYSTEM, state.themeMode)
        assertEquals(PaletteId.WALLPAPER, state.themePalette)
        assertEquals("serif", state.selectedFontId)
        assertTrue("加载前字体列表为空", state.fontOptions.isEmpty())
        assertFalse(state.showIntervalSheet)
        assertEquals("未切换语言前跟随系统", "system", state.currentLanguage)

        // 等设置加载完：DataStore 的读取跑在真实 IO 上，
        // 不等它的话用例结束时还有读取在飞，恢复时会跟下一个用例的 setMain 撞上
        awaitState(vm) { it.fontOptions.isNotEmpty() }
    }

    @Test
    fun `加载设置后状态与持久化值一致`() = runTest(testDispatcher) {
        // 偏好存储在同一个测试类内是跨用例共享的（甚至跨 Gradle 任务），
        // 所以先读出当前持久化的值，再看 ViewModel 能不能原样读回
        val persistedInterval = preferences.getUpdateIntervalHours()
        val persistedKeepCount = preferences.getHistoryKeepCount()

        awaitThemeLoadSettled()
        val vm = viewModel()

        // 字体列表来自偏好存储，拿到它即代表整轮设置都加载完了
        val state = awaitState(vm) { it.fontOptions.isNotEmpty() }
        assertEquals("已保存的更新间隔应被读回", persistedInterval, state.selectedInterval, 0f)
        assertEquals("已保存的保留条数应被读回", persistedKeepCount, state.historyKeepCount)
        assertEquals(ThemeManager.config.value.mode, state.themeMode)
        assertEquals(ThemeManager.config.value.palette, state.themePalette)
        assertEquals("serif", state.selectedFontId)
    }

    @Test
    fun `切换主题模式会更新主题管理器与状态`() = runTest(testDispatcher) {
        awaitThemeLoadSettled()
        val vm = viewModel()
        awaitState(vm) { it.fontOptions.isNotEmpty() }
        val before = ThemeManager.config.value.mode
        val target = if (before == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK

        vm.processIntent(SettingIntent.UpdateThemeMode(target))
        advanceUntilIdle()

        assertEquals("主题管理器应立即生效", target, ThemeManager.config.value.mode)
        assertEquals("已持久化的主题配置也应更新", target, ThemeManager.persisted.mode)
        assertEquals("状态应同步", target, vm.state.value.themeMode)
    }

    @Test
    fun `修改更新间隔会保存到偏好层并更新状态`() = runTest(testDispatcher) {
        val vm = viewModel()
        awaitState(vm) { it.fontOptions.isNotEmpty() }

        // 挑一个与当前持久化值不同的目标值，状态迁移才是无歧义的
        val persisted = preferences.getUpdateIntervalHours()
        val target = if (persisted == 6f) 12f else 6f

        vm.processIntent(SettingIntent.UpdateInterval(target))
        advanceUntilIdle()

        // 落盘发生在真实的 DataStore IO 上，状态回流即说明写盘已完成
        val state = awaitState(vm) { it.selectedInterval == target }
        assertEquals("状态应更新为目标间隔", target, state.selectedInterval, 0f)
        assertFalse("选择面板应收起", state.showIntervalSheet)
        assertEquals(
            "间隔应已落盘",
            target,
            preferences.getUpdateIntervalHours(),
            0f
        )
    }

    @Test
    fun `修改历史保留条数会更新状态并裁剪历史`() = runTest(testDispatcher) {
        // 同理：目标值要与当前持久化的不同，状态迁移才是无歧义的
        val persisted = preferences.getHistoryKeepCount()
        val keep = if (persisted == 1) 2 else 1

        database.sentenceDao().insertAll(
            listOf(
                entity("s1", createdAt = 1_000L),
                entity("s2", createdAt = 2_000L),
                entity("s3", createdAt = 3_000L)
            )
        )
        val vm = viewModel()
        awaitState(vm) { it.fontOptions.isNotEmpty() }

        vm.processIntent(SettingIntent.UpdateHistoryKeepCount(keep))
        advanceUntilIdle()

        // 裁剪是真实的 Room 写入，等状态回流即说明清理已完成
        val state = awaitState(vm) { it.historyKeepCount == keep }
        assertEquals(keep, state.historyKeepCount)
        assertFalse("选择面板应收起", state.showKeepCountSheet)

        val remaining = database.sentenceDao().getAllSentencesList()
        assertEquals("只应保留最新的 $keep 条", keep, remaining.size)
        assertEquals("s3", remaining.first().id)
    }

    private fun entity(id: String, createdAt: Long) = SentenceEntity(
        id = id,
        content = "内容 $id",
        originContentList = emptyList(),
        translateList = emptyList(),
        popularity = 0,
        title = "标题 $id",
        dynasty = "宋",
        author = "作者",
        matchTags = "",
        recommendedReason = "",
        cacheAt = "",
        createdAt = createdAt,
        isFavorite = false
    )

    // ==================== 纯归约函数 ====================
    //
    // 状态迁移全部集中在 reduce(state, intent) 里 —— 它不碰 IO、
    // 不依赖协程调度，因此可以脱离 VM 的异步路径直接断言。
    // 这几条不需要 advanceUntilIdle，也不会因为时序而偶发失败。

    @Test
    fun `归约函数把读回的设置落到状态上`() {
        val vm = viewModel()

        val next = vm.reduce(
            SettingState.initial(),
            SettingIntent.SettingsLoaded(
                selectedInterval = 6f,
                historyKeepCount = 100,
                themeMode = ThemeMode.DARK,
                themePalette = PaletteId.QINGHUA,
                selectedLineBreakMode = 2,
                backgroundColor = 0x11223344,
                textColor = 0x55667788,
                fontOptions = emptyList(),
                selectedFontId = "kaiti",
                currentLanguage = "system"
            )
        )

        assertEquals("更新间隔应被读回", 6f, next.selectedInterval, 0f)
        assertEquals("保留条数应被读回", 100, next.historyKeepCount)
        assertEquals(ThemeMode.DARK, next.themeMode)
        assertEquals(PaletteId.QINGHUA, next.themePalette)
        assertEquals(2, next.selectedLineBreakMode)
        assertEquals(0x11223344, next.backgroundColor)
        assertEquals(0x55667788, next.textColor)
        assertEquals("kaiti", next.selectedFontId)
        assertEquals("system", next.currentLanguage)
    }

    @Test
    fun `归约函数在落盘之后才更新间隔并收起面板`() {
        val vm = viewModel()
        val before = SettingState.initial().copy(showIntervalSheet = true)

        // 改间隔的意图本身不改状态 —— 写盘成功之后才由内部意图生效
        assertEquals(
            "改间隔的意图本身不应改状态",
            before,
            vm.reduce(before, SettingIntent.UpdateInterval(6f))
        )

        val after = vm.reduce(before, SettingIntent.IntervalUpdated(6f))
        assertEquals("落盘后间隔应更新", 6f, after.selectedInterval, 0f)
        assertFalse("落盘后选择面板应收起", after.showIntervalSheet)
    }

    @Test
    fun `归约函数管理各个弹层的开关`() {
        val vm = viewModel()
        val before = SettingState.initial()

        val opened = vm.reduce(before, SettingIntent.ShowIntervalSheet)
        assertTrue("更新频率面板应打开", opened.showIntervalSheet)

        val closed = vm.reduce(opened, SettingIntent.HideIntervalSheet)
        assertFalse("更新频率面板应收起", closed.showIntervalSheet)
    }

    @Test
    fun `归约函数在切换语言后更新当前语言`() {
        val vm = viewModel()

        val next = vm.reduce(
            SettingState.initial(),
            SettingIntent.LanguageChanged("english")
        )

        assertEquals("english", next.currentLanguage)
    }

    @Test
    fun `切换语言的意图经状态机后应更新当前语言`() = runTest(testDispatcher) {
        val vm = viewModel()
        awaitState(vm) { it.fontOptions.isNotEmpty() }

        // 走完整的 processIntent 路径：SetLanguage → 落盘 → LanguageChanged → 状态
        vm.processIntent(SettingIntent.SetLanguage("english"))
        advanceUntilIdle()

        val state = awaitState(vm) { it.currentLanguage == "english" }
        assertEquals("english", state.currentLanguage)
        assertEquals(
            "语言应已落盘",
            "english",
            LocaleManager.getLanguageSetting(context)
        )
    }

    @Test
    fun `确认自定义颜色后对话框应一并关闭`() {
        val vm = viewModel()
        val before = SettingState.initial().copy(
            showColorSheet = true,
            showCustomColorDialog = true
        )

        // 用户意图不改状态（要先落盘），色值由内部意图带回
        val after = vm.reduce(before, SettingIntent.BackgroundColorUpdated(0xFF123456.toInt()))

        assertEquals(0xFF123456.toInt(), after.backgroundColor)
        assertFalse("色块弹层应收起", after.showColorSheet)
        // 否则色值落盘、底层弹层收起，对话框却还开着，用户得再点一次「取消」
        assertFalse("自定义颜色对话框应一并关闭", after.showCustomColorDialog)
    }

    @Test
    fun `确认自定义文字色后文字色对话框应一并关闭`() {
        val vm = viewModel()
        val before = SettingState.initial().copy(
            showTextColorSheet = true,
            showCustomTextColorDialog = true
        )

        val after = vm.reduce(before, SettingIntent.TextColorUpdated(0xFF654321.toInt()))

        assertEquals(0xFF654321.toInt(), after.textColor)
        assertFalse("文字色块弹层应收起", after.showTextColorSheet)
        // 文字色与背景色是两个各自独立的对话框字段 ——
        // 这里若关错成 showCustomColorDialog，文字色的对话框就永远关不掉
        assertFalse("自定义文字色对话框应一并关闭", after.showCustomTextColorDialog)
    }

    @Test
    fun `读回设置时当前语言应一并落到状态`() {
        val vm = viewModel()

        val next = vm.reduce(
            SettingState.initial(),
            SettingIntent.SettingsLoaded(
                selectedInterval = 1f,
                historyKeepCount = 500,
                themeMode = ThemeMode.SYSTEM,
                themePalette = PaletteId.WALLPAPER,
                selectedLineBreakMode = 0,
                backgroundColor = 0,
                textColor = 0,
                fontOptions = emptyList(),
                selectedFontId = "serif",
                currentLanguage = "chinese"
            )
        )

        assertEquals("chinese", next.currentLanguage)
    }
}
