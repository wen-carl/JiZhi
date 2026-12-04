package com.jizhi.ui.detail

import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.Sentence

data class DetailState(
    val isLoading: Boolean = true,
    val sentence: Sentence? = null,
    val error: String? = null,
    val lineBreakMode: LineBreakMode = LineBreakMode.DEFAULT,
    val canToggleFavorite: Boolean = false
) {
    companion object {
        fun initial() = DetailState()
    }
}
