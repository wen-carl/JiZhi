package com.jizhi.core.data.remote

import com.jizhi.core.data.db.SentenceEntity
import kotlinx.serialization.Serializable

/**
 * 今日诗词 API 响应
 *
 * 字段名与接口返回的 JSON key 一致，无需 @SerialName。
 */
@Serializable
data class SentenceResponse(
    val status: String,                    // 响应状态
    val data: SentenceData? = null,        // 诗句数据
    val token: String = "",                // 用户令牌
    val ipAddress: String = "",            // IP 地址
    val errCode: Int? = null,              // 错误码
    val errMessage: String? = null         // 错误信息
)

/**
 * 诗句数据
 */
@Serializable
data class SentenceData(
    val id: String,                        // 诗句 ID
    val content: String,                   // 短句
    val popularity: Int = 0,               // 流行度
    val origin: SentenceOrigin? = null,    // 原始诗词信息
    val matchTags: List<String>? = null,   // 匹配标签
    val recommendedReason: String = "",    // 推荐理由
    val cacheAt: String = ""               // 缓存时间
)

/**
 * 原始诗词信息
 */
@Serializable
data class SentenceOrigin(
    val title: String = "",                // 标题
    val dynasty: String = "",              // 朝代
    val author: String = "",               // 作者
    val content: List<String>? = null,     // 全文
    val translate: List<String>? = null    // 翻译
)

/**
 * Token 响应
 */
@Serializable
data class TokenResponse(
    val status: String,                    // 响应状态
    val data: String = ""                  // Token 字符串
)

/**
 * 转换为数据库实体
 *
 * 收敛在此处，避免主屏与仓库各写一份 —— 此前两边不一致，
 * 主屏漏了朝代的「代」字后缀（【宋代】vs【宋】）。
 */
fun SentenceData.toEntity(): SentenceEntity = SentenceEntity(
    id = id,
    content = content,
    originContentList = origin?.content ?: emptyList(),
    translateList = origin?.translate ?: emptyList(),
    popularity = popularity,
    title = origin?.title ?: "未知",
    dynasty = (origin?.dynasty ?: "未知").removeSuffix("代"),
    author = origin?.author ?: "未知",
    matchTags = matchTags?.joinToString(",") ?: "",
    recommendedReason = recommendedReason,
    cacheAt = cacheAt
)
