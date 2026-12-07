package com.jizhi.ui.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.BuildConfig
import com.jizhi.core.data.DataConstants
import com.jizhi.core.data.di.IoDispatcher
import com.jizhi.core.data.remote.GitHubReleaseApiService
import com.jizhi.core.data.remote.GitHubReleaseDto
import com.jizhi.core.data.remote.VersionComparator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * 关于页状态机
 *
 * 网络结果不直接改状态，而是作为内部意图重新进来 —— 状态迁移因此落在一个
 * 纯函数里（[reduce]），不依赖协程与 IO，可以直接单测。
 */
@HiltViewModel
class AboutViewModel @Inject constructor(
    private val releaseApi: GitHubReleaseApiService,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _state = MutableStateFlow(AboutState.initial())
    val state: StateFlow<AboutState> = _state.asStateFlow()

    private val _sideEffect = MutableSharedFlow<AboutSideEffect>()
    val sideEffect: SharedFlow<AboutSideEffect> = _sideEffect.asSharedFlow()

    init {
        processIntent(AboutIntent.Load)
    }

    fun processIntent(intent: AboutIntent) {
        // 1. 纯状态迁移 —— 不碰 IO、不发副作用
        _state.update { reduce(it, intent) }

        // 2. 副作用
        when (intent) {
            is AboutIntent.Load -> loadVersion()
            is AboutIntent.CheckUpdate -> checkUpdate()
            is AboutIntent.OpenUrl -> openUrl(intent.url)
            is AboutIntent.UpdateChecked -> Unit
            is AboutIntent.VersionLoaded -> Unit
        }
    }

    /**
     * 纯状态归约
     *
     * 同样的 (state, intent) 永远得到同样的新状态。
     */
    internal fun reduce(state: AboutState, intent: AboutIntent): AboutState =
        when (intent) {
            is AboutIntent.Load -> state
            is AboutIntent.CheckUpdate -> state.copy(updateState = UpdateState.Checking)
            is AboutIntent.OpenUrl -> state
            is AboutIntent.UpdateChecked -> state.copy(updateState = intent.state)
            is AboutIntent.VersionLoaded -> state.copy(
                versionName = intent.versionName,
                buildDate = intent.buildDate
            )
        }

    private fun loadVersion() {
        processIntent(
            AboutIntent.VersionLoaded(
                versionName = VersionInfo.displayVersion(BuildConfig.VERSION_NAME),
                buildDate = VersionInfo.buildDate(BuildConfig.VERSION_CODE.toLong())
            )
        )
    }

    /**
     * 检查更新
     *
     * 任何失败都被吞进 [UpdateState.Failed] —— 无网、GitHub 限流都很常见，
     * 不该让「检查更新」变成一个会崩的按钮。
     */
    private fun checkUpdate() {
        viewModelScope.launch {
            val result = withContext(ioDispatcher) {
                runCatching { releaseApi.latestRelease() }
            }
            val updateState = result.fold(
                onSuccess = { it.toUpdateState() },
                onFailure = { UpdateState.Failed(it.message.orEmpty()) }
            )
            processIntent(AboutIntent.UpdateChecked(updateState))
        }
    }

    /**
     * 把 Release 响应翻译成「有没有新版本」
     */
    private fun GitHubReleaseDto.toUpdateState(): UpdateState {
        val remoteVersion = VersionComparator.normalize(tagName)
        if (!VersionComparator.isNewer(tagName, BuildConfig.VERSION_NAME)) {
            return UpdateState.Latest(remoteVersion)
        }

        // 优先给 APK 直链；没有 APK 资产就退回 Release 页。
        // 链接来自接口响应 —— 只放行 GitHub 自家的 https 直链，
        // 其余一律退回 Releases 页（见 [ExternalUrl]）。
        val apk = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        val rawUrl = apk?.browserDownloadUrl
            ?.takeIf { it.isNotBlank() }
            ?: htmlUrl.takeIf { it.isNotBlank() }
            ?: DataConstants.GITHUB_RELEASES_URL
        val url = ExternalUrl.sanitize(rawUrl, DataConstants.GITHUB_RELEASES_URL)
        return UpdateState.Available(remoteVersion, url)
    }

    private fun openUrl(url: String) {
        viewModelScope.launch {
            _sideEffect.emit(AboutSideEffect.OpenUrl(url))
        }
    }
}
