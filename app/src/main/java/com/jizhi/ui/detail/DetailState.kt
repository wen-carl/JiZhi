package com.jizhi.ui.detail

import com.jizhi.data.local.SentenceEntity

data class DetailState(
    val isLoading: Boolean = true,
    val sentence: SentenceEntity? = null,
    val error: String? = null,
    val canToggleFavorite: Boolean = false
) {
    companion object {
        fun initial() = DetailState()
    }
}
