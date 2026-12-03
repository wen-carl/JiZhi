package com.jizhi.core.data.repo

import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.data.remote.SentenceResponse
import kotlinx.coroutines.flow.Flow

/**
 * 诗句数据仓库
 *
 * 抽成接口是为了让 ViewModel 依赖抽象，
 * UI 测试可注入 Fake 实现而不必发起真实网络请求。
 */
interface SentenceRepository {

    /**
     * 获取今日推荐诗句（网络请求并落库）
     */
    suspend fun getTodaySentence(): Result<SentenceResponse>

    /**
     * 获取所有历史句子
     */
    fun getAllSentences(): Flow<List<SentenceEntity>>

    /**
     * 根据 ID 获取句子详情
     */
    suspend fun getSentenceById(id: String): SentenceEntity?

    /**
     * 根据 ID 获取句子（Flow 监听版本）
     */
    fun getSentenceByIdFlow(id: String): Flow<SentenceEntity?>

    /**
     * 获取句子总数
     */
    suspend fun getSentenceCount(): Int

    /**
     * 删除指定句子
     */
    suspend fun deleteSentence(id: String)

    /**
     * 清空所有历史记录
     */
    suspend fun clearAllHistory()

    /**
     * 从历史记录中获取随机句子
     */
    suspend fun getRandomSentenceFromHistory(): SentenceEntity?

    /**
     * 从历史记录中获取一条不同于 [excludeId] 的随机句子
     */
    suspend fun getRandomSentenceFromHistoryExcluding(excludeId: String): SentenceEntity?

    /**
     * 更新喜欢状态
     */
    suspend fun updateFavorite(id: String, isFavorite: Boolean)
}
