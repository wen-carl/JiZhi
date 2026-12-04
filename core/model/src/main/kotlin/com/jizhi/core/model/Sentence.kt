package com.jizhi.core.model

/**
 * 领域模型：一句诗
 *
 * 为什么要有它：数据库实体（core:data 的 `SentenceEntity`）是**存储细节**，
 * 表结构、列名、序列化方式都会随存储方案变化。一旦它越过 core:data 的边界，
 * UI 层就被绑死在 Room 的表结构上 —— 改一列要动每一处 Composable，
 * 换存储方案更是要重写整个 app 层。
 *
 * 因此这里定义一个纯 Kotlin 的领域模型：core:data 负责与实体/网络 DTO 双向映射，
 * app 层只认 `Sentence` 一个类型。字段与 `SentenceEntity` 一一对应，
 * 映射是纯字段搬运，不做任何语义变化。
 */
data class Sentence(
    val id: String,                     // 诗句唯一标识符
    val content: String,                // 诗句短句内容
    val originContentList: List<String> = emptyList(),  // 诗词全文
    val translateList: List<String> = emptyList(),      // 翻译内容
    val popularity: Int = 0,            // 流行度评分
    val title: String = "",             // 诗词标题
    val dynasty: String = "",           // 朝代
    val author: String = "",            // 作者
    val matchTags: String = "",         // 匹配标签（逗号分隔）
    val recommendedReason: String = "", // 推荐原因
    val cacheAt: String = "",           // 缓存时间
    val createdAt: Long = 0L,           // 创建时间
    val isFavorite: Boolean = false     // 是否被喜欢/收藏
) {
    /** 判断是否有翻译 */
    val hasTranslate: Boolean
        get() = translateList.isNotEmpty()
}
