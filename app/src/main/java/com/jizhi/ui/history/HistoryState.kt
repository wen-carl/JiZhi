package com.jizhi.ui.history

import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.data.db.SentenceEntity

data class HistoryState(
    val sentences: List<SentenceEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalCount: Int = 0,
    val lineBreakMode: LineBreakMode = LineBreakMode.DEFAULT,
    val showDeleteDialog: SentenceEntity? = null,
    val showClearAllDialog: Boolean = false
) {
    companion object {
        fun initial() = HistoryState(isLoading = true)
    }
}
