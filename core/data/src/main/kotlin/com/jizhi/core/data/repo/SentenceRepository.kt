package com.jizhi.core.data.repo

import com.jizhi.core.model.Sentence
import kotlinx.coroutines.flow.Flow

/**
 * 诗句数据仓库
 *
 * 抽成接口是为了让 ViewModel 依赖抽象，
 * UI 测试可注入 Fake 实现而不必发起真实网络请求。
 *
 * 对外一律使用领域模型 [Sentence] —— 网络 DTO 与 Room 实体都属于
 * core:data 的内部实现，不出现在这条契约上。
 */
interface SentenceRepository {

    /**
     * 获取今日推荐诗句（网络请求并落库）
     */
    suspend fun getTodaySentence(): Result<Sentence>

    /**
     * 获取「当前诗」—— 小组件当前展示的那首
     *
     * 首页与小组件显示同一首，靠这个方法对齐。
     * 没有当前诗（首次安装、用户清过历史）时返回 null。
     */
    suspend fun getCurrentSentence(): Sentence?

    /**
     * 获取所有历史句子
     */
    fun getAllSentences(): Flow<List<Sentence>>

    /**
     * 根据 ID 获取句子详情
     */
    suspend fun getSentenceById(id: String): Sentence?

    /**
     * 根据 ID 获取句子（Flow 监听版本）
     */
    fun getSentenceByIdFlow(id: String): Flow<Sentence?>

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
     *
     * 「当前诗」会留下 —— 小组件与首页正指着它，
     * 删掉的话小组件会退回内置默认句。
     */
    suspend fun clearAllHistory()

    /**
     * 从历史记录中随机取一条
     *
     * @param excludingId 要排除的 id ——「换一句」用它避免换回当前这首；
     *   为 null 时不排除任何一条
     */
    suspend fun getRandomSentenceFromHistory(excludingId: String? = null): Sentence?

    /**
     * 更新喜欢状态
     */
    suspend fun updateFavorite(id: String, isFavorite: Boolean)
}
