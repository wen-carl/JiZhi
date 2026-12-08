package com.jizhi.ui.main

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.repo.SentenceRepository
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.FakeWidgetPreferences
import com.jizhi.testing.fakeSentence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
 * 首页 ViewModel 单元测试
 *
 * 此前 ViewModel 的测试覆盖是 **0** —— 逻辑只能靠 instrumented 测试间接覆盖，
 * 且那 15 个用例测的是「界面有没有渲染」，不是「状态怎么变」。
 *
 * 有了可注入的调度器（core:data 的 `@IoDispatcher`）与可控的主线程调度器，
 * 这里可以直接断言状态机的每一次迁移。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainViewModelTest {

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
        // viewModelScope 默认跑在 Dispatchers.Main.immediate，
        // 换成测试调度器才能确定性地推进协程
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        // 先清 ViewModelStore：触发 onCleared() → 取消 viewModelScope，
        // 那条「永不结束」的换行模式订阅随之终止。
        // 不清的话它会跨用例泄漏，恢复时读 Dispatchers.Main，
        // 与下一个用例的 setMain 撞车 —— kotlinx-coroutines-test 会直接抛
        // "Dispatchers.Main is used concurrently with setting it"。
        // 顺序也不能反：必须先取消协程，再换回主调度器。
        viewModelStore.clear()
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: SentenceRepository) = MainViewModel(
        context = context,
        repository = repository,
        widgetPreferences = FakeWidgetPreferences(),
        widgetCache = WidgetCache(context)
    ).also { viewModelStore.put("vm", it) }

    @Test
    fun `首帧是加载中且既没有诗句也没有错误`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository())

        // 首屏加载由 ViewModel 在初始化时发起，协程还没推进，
        // 此刻页面仍是加载态
        assertNull(vm.state.value.sentence)
        assertNull(vm.state.value.error)
        // MainState 的初始态就是「加载中」—— 首帧先显示加载指示
        assertTrue(vm.state.value.isLoading)
    }

    @Test
    fun `加载今日诗句后状态带上诗句且清除错误`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val vm = viewModel(repository)

        advanceUntilIdle()

        val state = vm.state.value
        assertNotNull("应当加载出诗句", state.sentence)
        assertEquals("test-1", state.sentence?.id)
        assertEquals("好事近·帘外五更风", state.sentence?.title)
        assertNull(state.error)
        assertFalse(state.isLoading)
    }

    @Test
    fun `有当前诗时直接用它且不发起网络请求`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val vm = viewModel(repository)

        advanceUntilIdle()

        assertEquals(
            "首页与小组件显示同一首，不该另发一次网络请求",
            0,
            repository.networkCallCount
        )
        assertEquals("test-1", vm.state.value.sentence?.id)
    }

    @Test
    fun `加载失败时状态带错误文案且没有诗句`() = runTest(testDispatcher) {
        // 空列表 → 假仓库返回 Result.failure
        val vm = viewModel(FakeSentenceRepository())

        advanceUntilIdle()

        val state = vm.state.value
        assertNull("失败时不应有诗句", state.sentence)
        assertNotNull("失败时必须给出错误文案", state.error)
        assertFalse(state.isLoading)
    }

    @Test
    fun `换一句从本地历史取且不发起网络请求`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(
            listOf(
                fakeSentence(id = "s1"),
                fakeSentence(id = "s2")
            )
        )
        val vm = viewModel(repository)

        advanceUntilIdle()
        val callsAfterLoad = repository.networkCallCount

        vm.processIntent(MainIntent.Shuffle)
        advanceUntilIdle()

        assertEquals(
            "换一句不应发起网络请求",
            callsAfterLoad,
            repository.networkCallCount
        )
        assertNotNull(vm.state.value.sentence)
        assertFalse(vm.state.value.isShuffling)
    }

    /**
     * 换一句的「进行中」标记要能开也要能关
     *
     * 界面靠这个标记把按钮置灰、换上进度圈 ——
     * 标记不打开，用户点了没反应，只会以为坏了；
     * 标记不关，按钮就一直灰着。
     */
    @Test
    fun `换一句进行中打开标记结束后关闭`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(
            listOf(
                fakeSentence(id = "a", content = "帘外五更风，消受晓寒时节。"),
                fakeSentence(id = "b", content = "争教清夜负清光。")
            )
        )
        val vm = viewModel(repository)

        advanceUntilIdle()

        vm.processIntent(MainIntent.Shuffle)
        // 归约是同步的 —— 协程还没跑完，标记已经开了
        assertTrue("换一句进行中应打开标记", vm.state.value.isShuffling)

        advanceUntilIdle()
        assertFalse("换一句结束后应关闭标记", vm.state.value.isShuffling)
    }

    @Test
    fun `收藏切换后状态翻转且仓库被更新`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val vm = viewModel(repository)

        advanceUntilIdle()
        assertFalse("初始应为未收藏", vm.state.value.isFavorite)

        vm.processIntent(MainIntent.ToggleFavorite)
        advanceUntilIdle()

        assertTrue("点击后应变为已收藏", vm.state.value.isFavorite)
        assertTrue(
            "仓库里的收藏标记也应翻转",
            repository.sentences.value.first().isFavorite
        )
    }

    @Test
    fun `刷新失败时保留旧诗并提示错误而不是换成错误页`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val vm = viewModel(repository)
        advanceUntilIdle()
        assertNotNull(vm.state.value.sentence)

        val toasts = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.sideEffect.collect { effect ->
                if (effect is MainSideEffect.ShowToast) toasts += effect.message
            }
        }

        repository.failRequests = true
        vm.processIntent(MainIntent.Refresh)
        advanceUntilIdle()

        assertNotNull("刷新失败不该把屏幕上的诗清掉", vm.state.value.sentence)
        assertNull("刷新失败不该进入错误页状态", vm.state.value.error)
        assertEquals("失败应当提示一句", 1, toasts.size)
    }

    // ==================== 纯归约函数 ====================
    //
    // 状态迁移全部集中在 reduce(state, intent) 里 —— 它不碰 IO、
    // 不依赖协程调度，因此可以脱离 VM 的异步路径直接断言。
    // 这几条不需要 advanceUntilIdle，也不会因为时序而偶发失败。

    @Test
    fun `归约函数把加载成功落到状态上`() {
        val vm = viewModel(FakeSentenceRepository())
        val sentence = fakeSentence(id = "s1")

        val next = vm.reduce(MainState.initial(), MainIntent.LoadSucceeded(sentence))

        assertEquals("应带上加载到的诗句", sentence, next.sentence)
        assertFalse("加载完成后不应再是加载中", next.isLoading)
        assertNull("加载成功不应有错误", next.error)
        assertEquals("收藏标记取自诗句本身", sentence.isFavorite, next.isFavorite)
    }

    @Test
    fun `归约函数把加载失败落到错误上`() {
        val vm = viewModel(FakeSentenceRepository())

        val next = vm.reduce(MainState.initial(), MainIntent.LoadFailed("出错了"))

        assertEquals("出错了", next.error)
        assertFalse("加载结束后不应再是加载中", next.isLoading)
        assertNull("失败时不应有诗句", next.sentence)
    }

    @Test
    fun `归约函数在收藏写入之后才翻转收藏标记`() {
        val vm = viewModel(FakeSentenceRepository())
        val before = MainState.initial().copy(sentence = fakeSentence(id = "s1"))

        // 收藏意图本身不改状态 —— 仓库写成功之后才由内部意图翻转
        assertEquals("收藏意图本身不应改状态", before, vm.reduce(before, MainIntent.ToggleFavorite))

        val after = vm.reduce(before, MainIntent.FavoriteUpdated(true))
        assertTrue("收藏写入后应变为已收藏", after.isFavorite)
    }

    @Test
    fun `收藏翻转后两个状态来源保持一致`() {
        val vm = viewModel(FakeSentenceRepository())

        val before = MainState.initial().copy(sentence = fakeSentence(id = "s1"))
        val after = vm.reduce(before, MainIntent.FavoriteUpdated(true))

        // 界面读 isFavorite，取反读 sentence.isFavorite —— 两者必须同步，
        // 否则下一次取反按旧值算，那一次点击就被吞掉
        assertTrue("界面显示的收藏标记应翻转", after.isFavorite)
        assertEquals(
            "句子上的收藏标记应与界面显示的一致",
            after.isFavorite,
            after.sentence?.isFavorite
        )
    }

    @Test
    fun `连续两次收藏切换能回到初始状态`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val vm = viewModel(repository)

        advanceUntilIdle()

        vm.processIntent(MainIntent.ToggleFavorite)
        advanceUntilIdle()
        assertTrue("第一次点击应变为已收藏", vm.state.value.isFavorite)

        // 关键回归：取反读的是 state.isFavorite，
        // 若它与 sentence.isFavorite 不同步，这一次点击会被吞掉
        vm.processIntent(MainIntent.ToggleFavorite)
        advanceUntilIdle()
        assertFalse("第二次点击应回到未收藏", vm.state.value.isFavorite)
        assertFalse(
            "仓库里的收藏标记也应跟着回退",
            repository.sentences.value.first().isFavorite
        )
    }
}
