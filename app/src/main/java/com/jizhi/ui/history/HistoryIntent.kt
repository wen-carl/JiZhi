package com.jizhi.ui.history

import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.Sentence

/**
 * 历史页意图
 *
 * 分两类：
 *
 * - **用户意图**：由界面派发 —— 加载、删除、清空、收藏、更新小组件、导航、弹窗开关。
 * - **内部意图**：副作用的结果回灌 —— 开始加载、列表已到、加载失败、计数已刷新、
 *   删除成功、清空成功、操作失败、换行模式变更。
 *
 * 内部意图的存在是为了让**全部状态迁移落在一个纯函数里**
 * （见 [HistoryViewModel.reduce]）：异步操作的结果不再直接改状态，
 * 而是作为新的意图重新进来。这样状态机不依赖协程与 IO，可以直接单测。
 */
sealed interface HistoryIntent {

    /** 重新加载历史列表 */
    data object LoadHistory : HistoryIntent

    /** 删除一条历史 */
    data class DeleteSentence(val id: String) : HistoryIntent

    /** 清空全部历史 */
    data object ClearAllHistory : HistoryIntent

    /** 切换某条历史的收藏 */
    data class ToggleFavorite(val sentence: Sentence) : HistoryIntent

    /** 把某条历史更新到小组件 */
    data class UpdateWidget(val sentence: Sentence) : HistoryIntent

    data class NavigateToDetail(val sentenceId: String) : HistoryIntent
    data object NavigateBack : HistoryIntent

    data class ShowDeleteDialog(val sentence: Sentence) : HistoryIntent
    data object HideDeleteDialog : HistoryIntent
    data object ShowClearAllDialog : HistoryIntent
    data object HideClearAllDialog : HistoryIntent

    /** 错误提示已被消费（由 [HistoryViewModel.clearError] 派发） */
    data object ErrorCleared : HistoryIntent

    // ---------- 内部意图：副作用结果回灌 ----------

    /** 开始加载 —— 进入加载态 */
    data object HistoryLoadStarted : HistoryIntent

    /** 列表已到达 */
    data class HistoryLoaded(val sentences: List<Sentence>) : HistoryIntent

    /** 加载失败 */
    data class HistoryLoadFailed(val error: String) : HistoryIntent

    /** 总条数已刷新 */
    data class HistoryCountLoaded(val count: Int) : HistoryIntent

    /** 删除成功 —— 收起删除确认弹窗 */
    data object HistoryDeleted : HistoryIntent

    /** 清空成功 */
    data object HistoryCleared : HistoryIntent

    /** 操作失败（删除 / 清空 / 收藏） */
    data class HistoryActionFailed(val error: String) : HistoryIntent

    /** 换行模式变更（设置页改动后即时生效） */
    data class LineBreakModeChanged(val mode: LineBreakMode) : HistoryIntent
}
