package com.jizhi.core.data.db

import com.jizhi.core.model.Sentence

/**
 * 领域模型 ↔ Room 实体的映射
 *
 * 映射只在这里发生：core:data 之外的人只认 [Sentence]，
 * 实体这一侧的类型不会泄漏出去。
 */

/**
 * Room 实体 → 领域模型
 */
fun SentenceEntity.toDomain(): Sentence = Sentence(
    id = id,
    content = content,
    originContentList = originContentList,
    translateList = translateList,
    popularity = popularity,
    title = title,
    dynasty = dynasty,
    author = author,
    matchTags = matchTags,
    recommendedReason = recommendedReason,
    cacheAt = cacheAt,
    createdAt = createdAt,
    isFavorite = isFavorite
)

/**
 * 领域模型 → Room 实体
 */
fun Sentence.toEntity(): SentenceEntity = SentenceEntity(
    id = id,
    content = content,
    originContentList = originContentList,
    translateList = translateList,
    popularity = popularity,
    title = title,
    dynasty = dynasty,
    author = author,
    matchTags = matchTags,
    recommendedReason = recommendedReason,
    cacheAt = cacheAt,
    createdAt = createdAt,
    isFavorite = isFavorite
)
