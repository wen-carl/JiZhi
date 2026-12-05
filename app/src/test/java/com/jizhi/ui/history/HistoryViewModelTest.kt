package com.jizhi.ui.history

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.testing.FakeWidgetPreferences
import com.jizhi.core.data.repo.SentenceRepository
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 历史页 ViewModel 单元测试
 *
 * 与 [com.jizhi.ui.main.MainViewModelTest] 同一套写法：
 * 把主线程换成测试调度器，直接断言状态机的迁移，
 * 而不是「界面上有没有渲染出来」。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HistoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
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

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        // ViewModel 初始化时会订阅一次换行模式 —— 那是一次跑在真实 IO 上的
        // DataStore 读取。用例结束时它可能还在飞，恢复时会跟下一个用例的
        // setMain 撞上（kotlinx-coroutines-test 会直接抛并发异常）。
        // 这里给它一点时间落地，再把没跑完的任务收干净。
        viewModelStore.clear()
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: SentenceRepository) = HistoryViewModel(
        context = context,
        repository = repository,
        widgetPreferences = FakeWidgetPreferences(),
        widgetCache = WidgetCache(context)
    ).also { viewModelStore.put("vm", it) }

    @Test
    fun `初始状态是加载中且历史列表为空`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository())

        // init 里的加载协程还没被调度器跑起来，此刻就是初始态
        assertTrue("初始态应为加载中", vm.state.value.isLoading)
        assertTrue("初始态不应有历史", vm.state.value.sentences.isEmpty())
        assertEquals(0, vm.state.value.totalCount)
        assertNull(vm.state.value.error)

        advanceUntilIdle()

        assertFalse("加载完成后不应再是加载中", vm.state.value.isLoading)
        assertNull("加载失败才带错误", vm.state.value.error)
    }

    @Test
    fun `历史记录加载后出现在列表中`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(
            listOf(
                fakeSentence(id = "s1"),
                fakeSentence(id = "s2")
            )
        )
        val vm = viewModel(repository)

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals("两条历史都应出现", 2, state.sentences.size)
        assertEquals(listOf("s1", "s2"), state.sentences.map { it.id })
        assertEquals("计数应与仓库一致", 2, state.totalCount)
        assertNull(state.error)
    }

    @Test
    fun `删除一条历史后列表变短且计数减少`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(
            listOf(
                fakeSentence(id = "s1"),
                fakeSentence(id = "s2")
            )
        )
        val vm = viewModel(repository)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.sentences.size)

        vm.processIntent(HistoryIntent.DeleteSentence("s1"))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals("被删的那条不应还在", 1, state.sentences.size)
        assertEquals("s2", state.sentences.single().id)
        assertEquals("计数应同步减少", 1, state.totalCount)
        assertNull(state.error)
    }

    @Test
    fun `清空历史后列表为空且计数归零`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(
            listOf(
                fakeSentence(id = "s1"),
                fakeSentence(id = "s2")
            )
        )
        val vm = viewModel(repository)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.sentences.size)

        vm.processIntent(HistoryIntent.ClearAllHistory)
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue("历史应被清空", state.sentences.isEmpty())
        assertEquals(0, state.totalCount)
        assertFalse("清空确认弹窗应自动收起", state.showClearAllDialog)
    }

    @Test
    fun `收藏切换后列表中的收藏标记翻转`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence(id = "s1")))
        val vm = viewModel(repository)
        advanceUntilIdle()
        assertFalse("初始应为未收藏", vm.state.value.sentences.single().isFavorite)

        vm.processIntent(HistoryIntent.ToggleFavorite(fakeSentence(id = "s1")))
        advanceUntilIdle()

        assertTrue(
            "列表里的收藏标记应翻转",
            vm.state.value.sentences.single().isFavorite
        )
        assertTrue(
            "仓库里的收藏标记也应翻转",
            repository.sentences.value.single().isFavorite
        )
    }

    @Test
    fun `删除确认弹窗可以打开与关闭`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository(listOf(fakeSentence(id = "s1"))))
        advanceUntilIdle()

        vm.processIntent(HistoryIntent.ShowDeleteDialog(fakeSentence(id = "s1")))
        assertEquals("s1", vm.state.value.showDeleteDialog?.id)

        vm.processIntent(HistoryIntent.HideDeleteDialog)
        assertNull("弹窗关闭后不应再有内容", vm.state.value.showDeleteDialog)
    }

    // ==================== 纯归约函数 ====================
    //
    // 状态迁移全部集中在 reduce(state, intent) 里 —— 它不碰 IO、
    // 不依赖协程调度，因此可以脱离 VM 的异步路径直接断言。
    // 这几条不需要 advanceUntilIdle，也不会因为时序而偶发失败。

    @Test
    fun `归约函数把历史列表落到状态上`() {
        val vm = viewModel(FakeSentenceRepository())
        val sentences = listOf(fakeSentence(id = "s1"), fakeSentence(id = "s2"))

        val next = vm.reduce(HistoryState.initial(), HistoryIntent.HistoryLoaded(sentences))

        assertEquals("两条历史都应出现", sentences, next.sentences)
        assertFalse("加载完成后不应再是加载中", next.isLoading)
        assertNull("加载成功不应有错误", next.error)
    }

    @Test
    fun `归约函数把加载失败落到错误上`() {
        val vm = viewModel(FakeSentenceRepository())

        val next = vm.reduce(HistoryState.initial(), HistoryIntent.HistoryLoadFailed("出错了"))

        assertEquals("出错了", next.error)
        assertFalse("加载结束后不应再是加载中", next.isLoading)
    }

    @Test
    fun `归约函数在删除成功之后才收起确认弹窗`() {
        val vm = viewModel(FakeSentenceRepository())
        val before = HistoryState.initial().copy(showDeleteDialog = fakeSentence(id = "s1"))

        // 删除意图本身不改状态 —— 删成功之后才由内部意图收起弹窗
        assertEquals(
            "删除意图本身不应改状态",
            before,
            vm.reduce(before, HistoryIntent.DeleteSentence("s1"))
        )

        val after = vm.reduce(before, HistoryIntent.HistoryDeleted)
        assertNull("删除成功后应收起确认弹窗", after.showDeleteDialog)
    }
}
