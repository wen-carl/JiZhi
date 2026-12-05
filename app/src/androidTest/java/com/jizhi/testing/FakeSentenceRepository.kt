package com.jizhi.testing

import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.data.remote.SentenceData
import com.jizhi.core.data.remote.SentenceOrigin
import com.jizhi.core.data.remote.SentenceResponse
import com.jizhi.core.data.repo.SentenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * 测试用的假数据源
 *
 * 手写假实现而非 MockK —— Repository 接口很窄，
 * 假实现既能控制数据，又可作为 UI 测试的种子。
 */
class FakeSentenceRepository(
    initial: List<SentenceEntity> = emptyList()
) : SentenceRepository {

    val sentences = MutableStateFlow(initial)

    /** 记录是否发生过网络请求，供断言「换一句不发请求」 */
    var networkCalled = false
        private set

    /** 网络请求次数 —— 首屏加载本身会请求一次，断言需比较增量 */
    var networkCallCount = 0
        private set

    override suspend fun getTodaySentence(): Result<SentenceResponse> {
        networkCalled = true
        networkCallCount++
        val entity = sentences.value.firstOrNull()
            ?: return Result.failure(Exception("无数据"))
        return Result.success(
            SentenceResponse(
                status = "success",
                data = SentenceData(
                    id = entity.id,
                    content = entity.content,
                    popularity = entity.popularity,
                    origin = SentenceOrigin(
                        title = entity.title,
                        dynasty = entity.dynasty,
                        author = entity.author,
                        content = entity.originContentList,
                        translate = entity.translateList
                    ),
                    matchTags = entity.matchTags.split(",").filter { it.isNotBlank() },
                    recommendedReason = entity.recommendedReason,
                    cacheAt = entity.cacheAt
                ),
                token = "fake-token",
                ipAddress = "127.0.0.1"
            )
        )
    }

    override fun getAllSentences(): Flow<List<SentenceEntity>> = sentences

    override suspend fun getSentenceById(id: String): SentenceEntity? =
        sentences.value.find { it.id == id }

    override fun getSentenceByIdFlow(id: String): Flow<SentenceEntity?> =
        sentences.map { list -> list.find { it.id == id } }

    override suspend fun getSentenceCount(): Int = sentences.value.size

    override suspend fun deleteSentence(id: String) {
        sentences.value = sentences.value.filterNot { it.id == id }
    }

    override suspend fun clearAllHistory() {
        sentences.value = emptyList()
    }

    override suspend fun getRandomSentenceFromHistory(): SentenceEntity? =
        sentences.value.randomOrNull()

    override suspend fun getRandomSentenceFromHistoryExcluding(excludeId: String): SentenceEntity? =
        sentences.value.filterNot { it.id == excludeId }.randomOrNull()
            ?: sentences.value.randomOrNull()

    override suspend fun updateFavorite(id: String, isFavorite: Boolean) {
        sentences.value = sentences.value.map {
            if (it.id == id) it.copy(isFavorite = isFavorite) else it
        }
    }
}

/** 造一条测试用诗句 */
fun fakeSentence(
    id: String = "test-1",
    content: String = "帘外五更风，消受晓寒时节。",
    title: String = "好事近·帘外五更风",
    dynasty: String = "清代",
    author: String = "纳兰性德",
    isFavorite: Boolean = false
) = SentenceEntity(
    id = id,
    content = content,
    originContentList = listOf(
        "帘外五更风，消受晓寒时节。刚剩秋辇一半，拥透帘残月。",
        "争教清夜负清光。"
    ),
    translateList = emptyList(),
    popularity = 64600,
    title = title,
    dynasty = dynasty,
    author = author,
    matchTags = "凌晨,晚上,寒冷",
    recommendedReason = "",
    cacheAt = "2026-12-03T00:31:12.158",
    isFavorite = isFavorite
)
