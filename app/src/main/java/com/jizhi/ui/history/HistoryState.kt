package com.jizhi.ui.history

import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.Sentence

data class HistoryState(
    val sentences: List<Sentence> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalCount: Int = 0,
    val lineBreakMode: LineBreakMode = LineBreakMode.DEFAULT,
    val showDeleteDialog: Sentence? = null,
    val showClearAllDialog: Boolean = false
) {
    companion object {
        fun initial() = HistoryState(isLoading = true)
    }
}
