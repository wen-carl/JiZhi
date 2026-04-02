package com.jizhi.ui.main

import com.jizhi.data.local.SentenceEntity

data class MainState(
    val isLoading: Boolean = true,
    val sentence: SentenceEntity? = null,
    val error: String? = null,
    val isRefreshing: Boolean = false,
    val isFavorite: Boolean = false,
    val isWidgetMode: Boolean = false
) {
    companion object {
        fun initial() = MainState()
    }
}
