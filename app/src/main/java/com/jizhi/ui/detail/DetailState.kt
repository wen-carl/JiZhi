package com.jizhi.ui.detail

import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.model.LineBreakMode

data class DetailState(
    val isLoading: Boolean = true,
    val sentence: SentenceEntity? = null,
    val error: String? = null,
    val lineBreakMode: LineBreakMode = LineBreakMode.DEFAULT,
    val canToggleFavorite: Boolean = false
) {
    companion object {
        fun initial() = DetailState()
    }
}
