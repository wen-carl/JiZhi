package com.jizhi.ui.about

import com.jizhi.BuildConfig
import com.jizhi.core.data.DataConstants
import com.jizhi.core.data.remote.GitHubAssetDto
import com.jizhi.core.data.remote.GitHubReleaseApiService
import com.jizhi.core.data.remote.GitHubReleaseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 关于页 ViewModel 单元测试
 *
 * 重点验证检查更新这条链路：远端 tag → 是否更新 → 下载链接；
 * 以及失败时落到 [UpdateState.Failed] 而不是把异常抛给界面。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AboutViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun viewModel(
        release: GitHubReleaseDto = GitHubReleaseDto(),
        error: Throwable? = null
    ) = AboutViewModel(
        releaseApi = FakeReleaseApi(release, error),
        ioDispatcher = testDispatcher
    )

    @Test
    fun `载入后状态里带版本号与构建日期`() = runTest(testDispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.versionName.isNotEmpty())
        assertTrue(vm.state.value.buildDate.isNotEmpty())
    }

    @Test
    fun `远端版本不新时判定为已是最新`() = runTest(testDispatcher) {
        val vm = viewModel(release = GitHubReleaseDto(tagName = OLDER_VERSION))
        advanceUntilIdle()

        vm.processIntent(AboutIntent.CheckUpdate)
        advanceUntilIdle()

        assertTrue(vm.state.value.updateState is UpdateState.Latest)
    }

    @Test
    fun `远端版本更新时优先给出 APK 直链`() = runTest(testDispatcher) {
        val vm = viewModel(
            release = GitHubReleaseDto(
                tagName = newerVersion(),
                htmlUrl = "https://github.com/wen-carl/JiZhi/releases/tag/v1",
                assets = listOf(
                    GitHubAssetDto(
                        name = "JiZhi.apk",
                        browserDownloadUrl = "https://github.com/wen-carl/JiZhi/releases/download/v1/JiZhi.apk"
                    )
                )
            )
        )
        advanceUntilIdle()

        vm.processIntent(AboutIntent.CheckUpdate)
        advanceUntilIdle()

        val state = vm.state.value.updateState
        assertTrue("有新版时应给出下载链接", state is UpdateState.Available)
        assertEquals(
            "https://github.com/wen-carl/JiZhi/releases/download/v1/JiZhi.apk",
            (state as UpdateState.Available).downloadUrl
        )
    }

    @Test
    fun `没有 APK 资产时退回 Release 页`() = runTest(testDispatcher) {
        val vm = viewModel(
            release = GitHubReleaseDto(
                tagName = newerVersion(),
                htmlUrl = "https://github.com/wen-carl/JiZhi/releases/tag/v1"
            )
        )
        advanceUntilIdle()

        vm.processIntent(AboutIntent.CheckUpdate)
        advanceUntilIdle()

        val state = vm.state.value.updateState as UpdateState.Available
        assertEquals("https://github.com/wen-carl/JiZhi/releases/tag/v1", state.downloadUrl)
    }

    @Test
    fun `下载链接不在白名单里时退回 Releases 页`() = runTest(testDispatcher) {
        // 接口被篡改：直链指向别的域名 —— 不能照着打开
        val vm = viewModel(
            release = GitHubReleaseDto(
                tagName = newerVersion(),
                htmlUrl = "https://github.com/wen-carl/JiZhi/releases/tag/v1",
                assets = listOf(
                    GitHubAssetDto(
                        name = "JiZhi.apk",
                        browserDownloadUrl = "https://example.com/JiZhi.apk"
                    )
                )
            )
        )
        advanceUntilIdle()

        vm.processIntent(AboutIntent.CheckUpdate)
        advanceUntilIdle()

        val state = vm.state.value.updateState as UpdateState.Available
        assertEquals(DataConstants.GITHUB_RELEASES_URL, state.downloadUrl)
    }

    @Test
    fun `下载链接是自定义 scheme 时退回 Releases 页`() = runTest(testDispatcher) {
        val vm = viewModel(
            release = GitHubReleaseDto(
                tagName = newerVersion(),
                htmlUrl = "https://github.com/wen-carl/JiZhi/releases/tag/v1",
                assets = listOf(
                    GitHubAssetDto(
                        name = "JiZhi.apk",
                        browserDownloadUrl = "intent://evil#Intent;scheme=zxing;end"
                    )
                )
            )
        )
        advanceUntilIdle()

        vm.processIntent(AboutIntent.CheckUpdate)
        advanceUntilIdle()

        val state = vm.state.value.updateState as UpdateState.Available
        assertEquals(DataConstants.GITHUB_RELEASES_URL, state.downloadUrl)
    }

    @Test
    fun `网络失败时落到失败状态而不是抛出异常`() = runTest(testDispatcher) {
        val vm = viewModel(error = RuntimeException("网络不可用"))
        advanceUntilIdle()

        vm.processIntent(AboutIntent.CheckUpdate)
        advanceUntilIdle()

        assertTrue(vm.state.value.updateState is UpdateState.Failed)
    }

    @Test
    fun `检查中的状态先于结果出现`() = runTest(testDispatcher) {
        val vm = viewModel(release = GitHubReleaseDto(tagName = OLDER_VERSION))
        advanceUntilIdle()

        vm.processIntent(AboutIntent.CheckUpdate)
        assertTrue(vm.state.value.updateState is UpdateState.Checking)

        advanceUntilIdle()
        assertTrue(vm.state.value.updateState is UpdateState.Latest)
    }

    private class FakeReleaseApi(
        private val release: GitHubReleaseDto,
        private val error: Throwable? = null
    ) : GitHubReleaseApiService {
        override suspend fun latestRelease(): GitHubReleaseDto {
            error?.let { throw it }
            return release
        }
    }

    companion object {
        /**
         * 一个必定比当前版本旧的版本号
         *
         * `VERSION_NAME` 由发版脚本从最大 tag 推导，最小是 `00.00.01`，
         * 所以 `00.00.00` 必定更旧。
         */
        private const val OLDER_VERSION = "00.00.00"

        /** 一个必定比当前版本新的版本号 */
        private fun newerVersion(): String {
            val parts = BuildConfig.VERSION_NAME.removePrefix("v").split(".")
            val z = (parts.getOrNull(2)?.toIntOrNull() ?: 0) + 1
            return "99.99.%02d".format(z.coerceAtMost(99))
        }
    }
}
