package com.jizhi.ui.detail

import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.Sentence

/**
 * 详情页意图
 *
 * 分两类：
 *
 * - **用户意图**：由界面派发 —— 加载、收藏、返回。
 * - **内部意图**：副作用的结果回灌 —— 加载成功/失败、收藏已写入、换行模式变更。
 *
 * 内部意图的存在是为了让**全部状态迁移落在一个纯函数里**
 * （见 [DetailViewModel.reduce]）：异步操作的结果不再直接改状态，
 * 而是作为新的意图重新进来。这样状态机不依赖协程与 IO，可以直接单测。
 */
sealed interface DetailIntent {

    /** 按 id 加载诗句 */
    data class LoadSentence(val sentenceId: String) : DetailIntent

    /** 切换收藏 */
    data object ToggleFavorite : DetailIntent

    /** 返回上一页 */
    data object NavigateBack : DetailIntent

    // ---------- 内部意图：副作用结果回灌 ----------

    /** 加载成功 */
    data class LoadSucceeded(
        val sentence: Sentence,
        val canToggleFavorite: Boolean
    ) : DetailIntent

    /** 加载失败 */
    data class LoadFailed(val error: String) : DetailIntent

    /** 收藏已写入 */
    data class FavoriteUpdated(val sentence: Sentence) : DetailIntent

    /** 换行模式变更（设置页改动后即时生效） */
    data class LineBreakModeChanged(val mode: LineBreakMode) : DetailIntent
}
