package com.jizhi.ui.detail

sealed class DetailIntent {
    data class LoadSentence(val sentenceId: String) : DetailIntent()

    data object ToggleFavorite : DetailIntent()
    data object NavigateBack : DetailIntent()
}
