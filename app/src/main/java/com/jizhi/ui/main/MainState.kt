package com.jizhi.ui.main

import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.model.LineBreakMode

data class MainState(
    val isLoading: Boolean = true,
    val sentence: SentenceEntity? = null,
    val error: String? = null,
    val isRefreshing: Boolean = false,
    val isShuffling: Boolean = false,
    val isFavorite: Boolean = false,
    val lineBreakMode: LineBreakMode = LineBreakMode.DEFAULT,
    val isWidgetMode: Boolean = false
) {
    companion object {
        fun initial() = MainState()
    }
}
