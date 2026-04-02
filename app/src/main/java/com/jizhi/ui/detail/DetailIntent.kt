package com.jizhi.ui.detail

sealed class DetailIntent {
    data class LoadSentence(val sentenceId: String, val intentData: IntentDataHolder? = null) :
        DetailIntent()

    data object ToggleFavorite : DetailIntent()
    data object NavigateBack : DetailIntent()
}
