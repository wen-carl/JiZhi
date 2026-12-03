package com.jizhi.core.model

import kotlinx.serialization.Serializable

/**
 * 诗词领域模型
 *
 * 与持久化实体解耦：存储层的编码方式（Room 列、JSON 字段）不泄漏到这里。
 */
@Serializable
data class Sentence(
    /** 唯一标识 */
    val id: String,

    /** 短句 —— 每日推送的那一句 */
    val shortContent: String,

    /** 全文（按行） */
    val originLines: List<String> = emptyList(),

    /** 逐句翻译 */
    val translations: List<String> = emptyList(),

    /** 标题，如「好事近·帘外五更风」 */
    val title: String = "",

    /** 朝代 */
    val dynasty: String = "",

    /** 作者 */
    val author: String = "",

    /** 流行度 */
    val popularity: Int = 0,

    /** 匹配标签 */
    val tags: List<String> = emptyList(),

    /** 推荐理由 */
    val recommendedReason: String = "",

    /** 服务端缓存时间（ISO 字符串） */
    val cacheAt: String = "",

    /** 是否已收藏 */
    val isFavorite: Boolean = false
) {
    /** 全文，为空时回退到短句 */
    val displayLines: List<String>
        get() = originLines.ifEmpty { listOf(shortContent) }

    /** 是否有全文 */
    val hasOriginContent: Boolean
        get() = originLines.isNotEmpty()

    /** 是否有翻译 */
    val hasTranslate: Boolean
        get() = translations.isNotEmpty()
}
