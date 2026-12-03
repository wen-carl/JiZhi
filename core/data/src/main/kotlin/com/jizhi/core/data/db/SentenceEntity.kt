package com.jizhi.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 句子数据实体类
 *
 * 存储从今日诗词 API 获取的诗句。
 * 列表字段以 JSON 文本落库（见 [Converters]）。
 */
@Entity(tableName = "sentences")
data class SentenceEntity(
    @PrimaryKey
    val id: String,                    // 诗句唯一标识符
    val content: String,               // 诗句短句内容
    val originContentList: List<String> = emptyList(),  // 诗词全文
    val translateList: List<String> = emptyList(),      // 翻译内容
    val popularity: Int,               // 流行度评分
    val title: String,                 // 诗词标题
    val dynasty: String,               // 朝代
    val author: String,                // 作者
    val matchTags: String = "",        // 匹配标签（逗号分隔）
    val recommendedReason: String = "",// 推荐原因
    val cacheAt: String = "",          // 缓存时间
    val createdAt: Long = System.currentTimeMillis(),  // 创建时间
    val isFavorite: Boolean = false    // 是否被喜欢/收藏
) {
    /** 判断是否有翻译 */
    val hasTranslate: Boolean
        get() = translateList.isNotEmpty()
}
