package com.jizhi.ui.main

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.testing.FakeWidgetPreferences
import com.jizhi.core.data.repo.SentenceRepository
import com.jizhi.testing.FakeSentenceRepository
import com.jizhi.testing.fakeSentence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: SentenceRepository) = MainViewModel(
        context = context,
        repository = repository,
        widgetPreferences = FakeWidgetPreferences(),
        widgetCache = WidgetCache(context)
    ).also { viewModelStore.put("vm", it) }

    @Test
    fun `初始状态是加载中且既没有诗句也没有错误`() = runTest(testDispatcher) {
        val vm = viewModel(FakeSentenceRepository())
        advanceUntilIdle()

        assertNull(vm.state.value.sentence)
        assertNull(vm.state.value.error)
        // MainState 的初始态就是「加载中」—— 首帧先显示加载指示
        assertTrue(vm.state.value.isLoading)
    }

    @Test
    fun `加载今日诗句后状态带上诗句且清除错误`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val vm = viewModel(repository)

        vm.processIntent(MainIntent.LoadTodaySentence())
        advanceUntilIdle()

        val state = vm.state.value
        assertNotNull("应当加载出诗句", state.sentence)
        assertEquals("test-1", state.sentence?.id)
        assertEquals("好事近·帘外五更风", state.sentence?.title)
        assertNull(state.error)
        assertFalse(state.isLoading)
    }

    @Test
    fun `加载失败时状态带错误文案且没有诗句`() = runTest(testDispatcher) {
        // 空列表 → 假仓库返回 Result.failure
        val vm = viewModel(FakeSentenceRepository())

        vm.processIntent(MainIntent.LoadTodaySentence())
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

        vm.processIntent(MainIntent.LoadTodaySentence())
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

    @Test
    fun `收藏切换后状态翻转且仓库被更新`() = runTest(testDispatcher) {
        val repository = FakeSentenceRepository(listOf(fakeSentence()))
        val vm = viewModel(repository)

        vm.processIntent(MainIntent.LoadTodaySentence())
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
}
