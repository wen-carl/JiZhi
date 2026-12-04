package com.jizhi.ui.history

import com.jizhi.core.model.Sentence

sealed class HistoryIntent {
    data object LoadHistory : HistoryIntent()
    data class DeleteSentence(val id: String) : HistoryIntent()
    data object ClearAllHistory : HistoryIntent()
    data class ToggleFavorite(val sentence: Sentence) : HistoryIntent()
    data class UpdateWidget(val sentence: Sentence) : HistoryIntent()
    data class NavigateToDetail(val sentenceId: String) : HistoryIntent()
    data object NavigateBack : HistoryIntent()
    data class ShowDeleteDialog(val sentence: Sentence) : HistoryIntent()
    data object HideDeleteDialog : HistoryIntent()
    data object ShowClearAllDialog : HistoryIntent()
    data object HideClearAllDialog : HistoryIntent()
}
