package com.jizhi.ui.history

import com.jizhi.core.data.db.SentenceEntity

sealed class HistoryIntent {
    data object LoadHistory : HistoryIntent()
    data class DeleteSentence(val id: String) : HistoryIntent()
    data object ClearAllHistory : HistoryIntent()
    data class ToggleFavorite(val sentence: SentenceEntity) : HistoryIntent()
    data class UpdateWidget(val sentence: SentenceEntity) : HistoryIntent()
    data class NavigateToDetail(val sentenceId: String) : HistoryIntent()
    data object NavigateBack : HistoryIntent()
    data class ShowDeleteDialog(val sentence: SentenceEntity) : HistoryIntent()
    data object HideDeleteDialog : HistoryIntent()
    data object ShowClearAllDialog : HistoryIntent()
    data object HideClearAllDialog : HistoryIntent()
}
