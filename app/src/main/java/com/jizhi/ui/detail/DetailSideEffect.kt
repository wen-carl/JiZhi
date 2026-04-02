package com.jizhi.ui.detail

sealed class DetailSideEffect {
    data object NavigateBack : DetailSideEffect()
}
