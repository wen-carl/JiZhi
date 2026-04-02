package com.jizhi.ui.main

sealed class MainIntent {
    data class LoadTodaySentence(
        val fromWidget: Boolean = false,
        val onWidgetLoadComplete: (() -> Unit)? = null
    ) : MainIntent()

    data object ToggleFavorite : MainIntent()
    data object Refresh : MainIntent()
    data class NavigateToDetail(val sentenceId: String) : MainIntent()
    data object NavigateToHistory : MainIntent()
    data object NavigateToSettings : MainIntent()
}
