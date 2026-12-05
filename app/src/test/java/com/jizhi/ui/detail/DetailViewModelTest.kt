package com.jizhi.ui.detail

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.jizhi.R
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.model.LineBreakMode
import com.jizhi.testing.FakeWidgetPreferences
import com.jizhi.core.data.repo.SentenceRepository
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 详情页 ViewModel 单元测试
 *
 * 覆盖三条主线：按 id 取诗、取不到时的错误态、收藏开关。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DetailViewModelTest {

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

    private fun viewModel(repository: SentenceRepository) = DetailViewModel(
        context = context,
        repository = repository,
        widgetCache = WidgetCache(context),
        widgetPreferences = FakeWidgetPreferences()
    ).also { viewModelStore.put("vm", it) }

    /**
     * 等状态满足条件
     *
     * 小组件缓存的读取跑在真实 IO 上，回调要靠测试调度器才能继续推进。
     * 这里在等的时候自己把调度器转起来 —— 否则排队的任务没人跑，
     * 状态永远等不到（用例只会报一个看不出所以然的超时）。
     */
    private suspend fun awaitState(
        vm: DetailViewModel,
        predicate: (DetailState) -> Boolean
    ): DetailState {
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

    @Test
    fun `初始状态是加载中且既没有诗句也没有错误`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository(listOf(fakeSentence(id = "s1"))))

        assertTrue("初始态应为加载中", vm.state.value.isLoading)
        assertNull("初始态不应有诗句", vm.state.value.sentence)
        assertNull("初始态不应有错误", vm.state.value.error)
        assertFalse("初始态不可收藏", vm.state.value.canToggleFavorite)
    }

    @Test
    fun `按 id 加载诗句后状态带上诗句`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository(listOf(fakeSentence(id = "s1"))))

        vm.processIntent(DetailIntent.LoadSentence("s1"))
        advanceUntilIdle()

        val state = vm.state.value
        assertNotNull("应当加载出诗句", state.sentence)
        assertEquals("s1", state.sentence?.id)
        assertEquals("好事近·帘外五更风", state.sentence?.title)
        assertFalse("加载完成后不应再是加载中", state.isLoading)
        assertNull("加载成功不应有错误", state.error)
        assertTrue("库里有这句才能收藏", state.canToggleFavorite)
    }

    @Test
    fun `加载不存在的 id 时给出错误且没有诗句`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository(listOf(fakeSentence(id = "s1"))))

        vm.processIntent(DetailIntent.LoadSentence("missing"))
        advanceUntilIdle()

        // 取不到时会回退到小组件缓存，那是一次真实的 DataStore 读取，
        // 等错误文案出现即代表这次查找已经结束
        val state = awaitState(vm) { it.error != null }
        assertEquals(context.getString(R.string.error_not_found), state.error)
        assertNull("查不到时不应有诗句", state.sentence)
        assertFalse("查找结束后不应再是加载中", state.isLoading)
    }

    @Test
    fun `空 id 直接给出错误且不加载诗句`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository(listOf(fakeSentence(id = "s1"))))

        vm.processIntent(DetailIntent.LoadSentence(""))
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(context.getString(R.string.error_invalid_id), state.error)
        assertNull(state.sentence)
        assertFalse(state.isLoading)
    }

    @Test
    fun `收藏切换后状态翻转`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence(id = "s1")))
        val vm = viewModel(repository)

        vm.processIntent(DetailIntent.LoadSentence("s1"))
        advanceUntilIdle()
        assertEquals("初始应为未收藏", false, vm.state.value.sentence?.isFavorite)

        vm.processIntent(DetailIntent.ToggleFavorite)
        advanceUntilIdle()

        assertEquals("点击后应变为已收藏", true, vm.state.value.sentence?.isFavorite)
        assertTrue(
            "仓库里的收藏标记也应翻转",
            repository.sentences.value.single().isFavorite
        )
    }

    @Test
    fun `没加载过诗句时收藏切换不改变状态`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository(listOf(fakeSentence(id = "s1"))))
        advanceUntilIdle()

        vm.processIntent(DetailIntent.ToggleFavorite)
        advanceUntilIdle()

        assertNull("没有当前诗句时不应产生收藏", vm.state.value.sentence)
        assertFalse(vm.state.value.canToggleFavorite)
    }

    // ==================== 纯归约函数 ====================
    //
    // 状态迁移全部集中在 reduce(state, intent) 里 —— 它不碰 IO、
    // 不依赖协程调度，因此可以脱离 VM 的异步路径直接断言。
    // 这三条不需要 advanceUntilIdle，也不会因为时序而偶发失败。

    @Test
    fun `归约函数把加载成功落到状态上`() {
        val vm = viewModel(FakeSentenceRepository(listOf(fakeSentence(id = "s1"))))
        val sentence = fakeSentence(id = "s1")

        val next = vm.reduce(
            DetailState.initial(),
            DetailIntent.LoadSucceeded(sentence, canToggleFavorite = true)
        )

        assertEquals(sentence, next.sentence)
        assertFalse(next.isLoading)
        assertNull(next.error)
        assertTrue(next.canToggleFavorite)
    }

    @Test
    fun `归约函数把加载失败落到错误上`() {
        val vm = viewModel(FakeSentenceRepository())

        val next = vm.reduce(
            DetailState.initial(),
            DetailIntent.LoadFailed("出错了")
        )

        assertEquals("出错了", next.error)
        assertFalse(next.isLoading)
        assertNull(next.sentence)
    }

    @Test
    fun `归约函数对无副作用的意图保持状态不变`() {
        val vm = viewModel(FakeSentenceRepository())
        val before = DetailState.initial().copy(lineBreakMode = LineBreakMode.AUTO_PUNCTUATION)

        assertEquals(before, vm.reduce(before, DetailIntent.ToggleFavorite))
        assertEquals(before, vm.reduce(before, DetailIntent.NavigateBack))
    }
}
