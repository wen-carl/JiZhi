package com.jizhi.ui.main

import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.Sentence

/**
 * 首页意图
 *
 * 分两类：
 *
 * - **用户意图**：由界面派发 —— 加载、收藏、换一句、刷新、导航。
 * - **内部意图**：副作用的结果回灌 —— 开始加载、加载成功/失败、收藏已写入、
 *   换一句的结果、刷新结束、换行模式变更。
 *
 * 内部意图的存在是为了让**全部状态迁移落在一个纯函数里**
 * （见 [MainViewModel.reduce]）：异步操作的结果不再直接改状态，
 * 而是作为新的意图重新进来。这样状态机不依赖协程与 IO，可以直接单测。
 */
sealed interface MainIntent {

    /** 加载今日诗句 */
    data class LoadTodaySentence(
        val fromWidget: Boolean = false
    ) : MainIntent

    /** 切换收藏 */
    data object ToggleFavorite : MainIntent

    /** 换一句 —— 从本地历史中随机取一条（离线可用，不发网络请求） */
    data object Shuffle : MainIntent

    /** 刷新 —— 重新向服务端拉取今日推荐 */
    data object Refresh : MainIntent

    data class NavigateToDetail(val sentenceId: String) : MainIntent
    data object NavigateToHistory : MainIntent
    data object NavigateToSettings : MainIntent

    // ---------- 内部意图：副作用结果回灌 ----------

    /** 请求已发出 —— 进入加载态 */
    data object LoadStarted : MainIntent

    /** 加载成功（今日句 / 小组件缓存 / 本地历史都汇到这里） */
    data class LoadSucceeded(val sentence: Sentence) : MainIntent

    /** 加载失败 */
    data class LoadFailed(val error: String) : MainIntent

    /** 诗句订阅流有更新 */
    data class SentenceUpdated(val sentence: Sentence) : MainIntent

    /** 收藏已写入 */
    data class FavoriteUpdated(val isFavorite: Boolean) : MainIntent

    /** 换一句成功 */
    data class Shuffled(val sentence: Sentence) : MainIntent

    /** 换一句没取到 —— 回落到拉取今日 */
    data object ShuffleExhausted : MainIntent

    /** 刷新结束 */
    data object RefreshFinished : MainIntent

    /** 换行模式变更（设置页改动后即时生效） */
    data class LineBreakModeChanged(val mode: LineBreakMode) : MainIntent
}
