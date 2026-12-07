package com.jizhi.testing

import com.jizhi.core.data.repo.SentenceRepository
import com.jizhi.core.model.Sentence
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
    initial: List<Sentence> = emptyList()
) : SentenceRepository {

    val sentences = MutableStateFlow(initial)

    /** 记录是否发生过网络请求，供断言「换一句不发请求」 */
    var networkCalled = false
        private set

    /** 网络请求次数 —— 首屏加载本身会请求一次，断言需比较增量 */
    var networkCallCount = 0
        private set

    /** 让之后的网络请求一律失败 —— 用来测「刷新失败时旧诗留在屏幕上」 */
    var failRequests: Boolean = false

    override suspend fun getTodaySentence(): Result<Sentence> {
        networkCalled = true
        networkCallCount++
        if (failRequests) {
            return Result.failure(Exception("网络不可用"))
        }
        val sentence = sentences.value.firstOrNull()
            ?: return Result.failure(Exception("无数据"))
        // 与真实仓库保持一致：
        // - 朝代去掉末尾的「代」字（网络 DTO → 领域模型的统一映射）
        // - 不携带本地收藏状态（收藏由 getSentenceByIdFlow 的订阅流回填）
        return Result.success(
            sentence.copy(
                dynasty = sentence.dynasty.removeSuffix("代"),
                isFavorite = false
            )
        )
    }

    /**
     * 「当前诗」就是假仓库里的第一条
     *
     * 真实实现读的是小组件当前指向的那条；测试里没有小组件，
     * 直接给出唯一的那条即可 —— 首屏因此是确定的，不依赖设备状态。
     */
    override suspend fun getCurrentSentence(): Sentence? = sentences.value.firstOrNull()

    override fun getAllSentences(): Flow<List<Sentence>> = sentences

    override suspend fun getSentenceById(id: String): Sentence? =
        sentences.value.find { it.id == id }

    override fun getSentenceByIdFlow(id: String): Flow<Sentence?> =
        sentences.map { list -> list.find { it.id == id } }

    override suspend fun getSentenceCount(): Int = sentences.value.size

    override suspend fun deleteSentence(id: String) {
        sentences.value = sentences.value.filterNot { it.id == id }
    }

    override suspend fun clearAllHistory() {
        sentences.value = emptyList()
    }

    override suspend fun getRandomSentenceFromHistory(excludingId: String?): Sentence? {
        val list = sentences.value
        if (excludingId == null) return list.randomOrNull()
        return list.filterNot { it.id == excludingId }.randomOrNull() ?: list.randomOrNull()
    }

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
) = Sentence(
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
    createdAt = System.currentTimeMillis(),
    isFavorite = isFavorite
)
