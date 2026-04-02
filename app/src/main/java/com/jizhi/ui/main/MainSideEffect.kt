package com.jizhi.ui.main

sealed class MainSideEffect {
    data class NavigateToDetail(val sentenceId: String) : MainSideEffect()
    data object NavigateToHistory : MainSideEffect()
    data object NavigateToSettings : MainSideEffect()
    data class ShowToast(val message: String) : MainSideEffect()
}
