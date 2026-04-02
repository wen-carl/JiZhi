package com.jizhi.ui.history

sealed class HistorySideEffect {
    data class NavigateToDetail(val sentenceId: String) : HistorySideEffect()
    data object NavigateBack : HistorySideEffect()
    data class ShowToast(val message: String) : HistorySideEffect()
}
