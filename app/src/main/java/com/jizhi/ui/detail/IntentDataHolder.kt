package com.jizhi.ui.detail

import com.jizhi.data.local.SentenceEntity

data class IntentDataHolder(
    val content: String,
    val originContentList: List<String> = emptyList(),
    val translateList: List<String> = emptyList(),
    val title: String,
    val dynasty: String,
    val author: String,
    val isFavorite: Boolean = false
) {
    fun toSentenceEntity(): SentenceEntity {
        return SentenceEntity(
            id = "intent_${content.hashCode()}",
            content = content,
            originContentList = originContentList,
            translateList = translateList,
            popularity = 0,
            title = title,
            dynasty = dynasty,
            author = author,
            matchTags = "",
            recommendedReason = "",
            cacheAt = "",
            isFavorite = isFavorite,
            isFromWidget = true
        )
    }
}
