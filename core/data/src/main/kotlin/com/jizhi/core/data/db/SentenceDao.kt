package com.jizhi.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 句子数据访问对象接口
 * 提供对句子数据库表的各种操作
 */
@Dao
interface SentenceDao {

    /**
     * 插入单条句子数据
     * 如果主键冲突则替换
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sentence: SentenceEntity)

    /**
     * 批量插入句子数据
     * 如果主键冲突则替换
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sentences: List<SentenceEntity>)

    /**
     * 获取所有句子（按创建时间倒序排列）
     */
    @Query("SELECT * FROM sentences ORDER BY createdAt DESC")
    fun getAllSentences(): Flow<List<SentenceEntity>>

    /**
     * 获取所有句子列表（非Flow版本）
     */
    @Query("SELECT * FROM sentences ORDER BY createdAt DESC")
    suspend fun getAllSentencesList(): List<SentenceEntity>

    /**
     * 获取最近N条句子
     */
    @Query("SELECT * FROM sentences ORDER BY createdAt DESC LIMIT :limit")
    fun getRecentSentences(limit: Int): Flow<List<SentenceEntity>>

    /**
     * 获取最近N条句子（同步版本，用于 widget）
     */
    @Query("SELECT * FROM sentences ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentSentencesSync(limit: Int): List<SentenceEntity>

    /**
     * 根据ID获取句子（返回 Flow，数据库更新时自动通知）
     */
    @Query("SELECT * FROM sentences WHERE id = :id")
    fun getSentenceByIdFlow(id: String): Flow<SentenceEntity?>

    /**
     * 根据ID获取句子（挂起函数，一次性查询）
     */
    @Query("SELECT * FROM sentences WHERE id = :id")
    suspend fun getSentenceById(id: String): SentenceEntity?

    /**
     * 获取句子总数
     */
    @Query("SELECT COUNT(*) FROM sentences")
    suspend fun getCount(): Int

    /**
     * 删除指定句子
     */
    @Query("DELETE FROM sentences WHERE id = :id")
    suspend fun deleteById(id: String)

    /**
     * 清空所有句子，但留下 [keepId] 指向的那首
     *
     * 那首是「当前诗」—— 小组件与首页都指着它，
     * 删掉的话小组件会退回内置默认句，详情页也打不开它。
     * 没有当前诗时传空串即可（没有哪一行的 id 是空串）。
     */
    @Query("DELETE FROM sentences WHERE id != :keepId")
    suspend fun deleteAllExcept(keepId: String)

    /**
     * 删除旧数据（保留最近的 N 条）
     *
     * **收藏项永不被删除** —— 用户主动收藏的旧句往往落在窗口之外，
     * 若一并删除会造成收藏静默消失。
     *
     * **当前诗也不被删除** —— 它是小组件与首页正在展示的那句，
     * 哪怕它的 createdAt 很旧（重复拉到同一首时会保留原值）。
     */
    @Query(
        """
        DELETE FROM sentences
        WHERE isFavorite = 0
          AND id != :keepId
          AND id NOT IN (SELECT id FROM sentences ORDER BY createdAt DESC LIMIT :keepCount)
        """
    )
    suspend fun deleteOldData(keepCount: Int, keepId: String)

    /**
     * 检查句子是否已存在
     */
    @Query("SELECT EXISTS(SELECT 1 FROM sentences WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    /**
     * 检查句子是否已喜欢
     */
    @Query("SELECT isFavorite FROM sentences WHERE id = :id")
    suspend fun isFavorite(id: String): Boolean

    /**
     * 更新喜欢状态
     */
    @Query("UPDATE sentences SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: String, isFavorite: Boolean)

    /**
     * 获取所有喜欢的句子
     */
    @Query("SELECT * FROM sentences WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun getFavoriteSentences(): Flow<List<SentenceEntity>>

    /**
     * 随机获取一条句子
     */
    @Query("SELECT * FROM sentences ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomSentence(): SentenceEntity?

    /**
     * 随机获取一条不同于 [excludeId] 的句子
     *
     * 「换一句」用：避免连续两次给出同一句。
     * 历史中只有一条时，回退到该条本身。
     */
    @Query("SELECT * FROM sentences WHERE id != :excludeId ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomSentenceExcluding(excludeId: String): SentenceEntity?
}
