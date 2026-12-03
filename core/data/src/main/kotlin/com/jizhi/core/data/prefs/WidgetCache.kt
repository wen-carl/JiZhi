package com.jizhi.core.data.prefs

import com.jizhi.core.data.db.SentenceEntity

/**
 * 小组件缓存的完整句子数据
 */
data class WidgetSentenceData(
    val id: String = "",
    val content: String,
    val title: String = "诗词",
    val dynasty: String = "未知",
    val author: String = "未知",
    val originContentList: List<String> = emptyList(),
    val translateList: List<String> = emptyList(),
    val isFavorite: Boolean = false
)

/**
 * 小组件渲染所需的最小数据集
 */
data class WidgetCacheData(
    val content: String = "",
    val title: String = "",
    val dynasty: String = "",
    val author: String = ""
)

/**
 * 小组件缓存的句子转为数据库实体
 *
 * 详情页在 Room 里查不到句子时（例如从小组件点进来、而该句已被
 * 历史清理删除），用它兜底以免显示「未找到该诗句」。
 */
fun WidgetSentenceData.toEntity(): SentenceEntity = SentenceEntity(
    id = id.ifEmpty { "widget_${content.hashCode()}" },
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
    isFavorite = isFavorite
)
