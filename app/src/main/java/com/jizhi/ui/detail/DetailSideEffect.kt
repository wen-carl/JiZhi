package com.jizhi.ui.detail

sealed class DetailSideEffect {
    data object NavigateBack : DetailSideEffect()

    /** 一次性提示（如收藏失败） */
    data class ShowToast(val message: String) : DetailSideEffect()
}
