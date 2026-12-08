package com.jizhi.core.data.repo

import android.content.Context
import com.jizhi.core.data.db.SentenceDao
import com.jizhi.core.data.db.toDomain
import com.jizhi.core.data.db.toEntity
import com.jizhi.core.data.di.IoDispatcher
import com.jizhi.core.data.prefs.DataStoreManager
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.remote.JinrishiciApiService
import com.jizhi.core.data.remote.isSuccess
import com.jizhi.core.data.remote.successData
import com.jizhi.core.data.remote.toDomain
import com.jizhi.core.model.Sentence
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 拉取今日诗句失败
 *
 * 只携带服务端的原始错误信息，不含任何本地化文案 ——
 * 面向用户的错误提示由 app 层按当前语言给出。
 */
class SentenceRequestException(val errMessage: String?) : Exception(errMessage)

/**
 * 诗句数据仓库实现
 *
 * 整合网络请求与本地数据库操作。
 */
@Singleton
class DefaultSentenceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sentenceDao: SentenceDao,
    private val apiService: JinrishiciApiService,
    private val widgetCache: WidgetCache,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : SentenceRepository {

    /**
     * 取「当前诗」—— 小组件当前展示的那首
     *
     * 指针（id）存在小组件缓存里，正文与收藏状态一律以 Room 为准。
     */
    override suspend fun getCurrentSentence(): Sentence? = withContext(ioDispatcher) {
        val id = widgetCache.getCurrentSentenceId()
        if (id.isEmpty()) return@withContext null
        sentenceDao.getSentenceById(id)?.toDomain()
    }

    override suspend fun getTodaySentence(): Result<Sentence> = withContext(ioDispatcher) {
        try {
            val token = getOrCreateToken()
            val response = apiService.getSentence(token)

            val data = response.successData
            if (data != null) {
                // 保存到数据库。
                // insert 是 REPLACE 语义，会删旧行再插新行 ——
                // 必须先取出旧行，把收藏标记与原 createdAt 带过来，
                // 否则每次拉取今日句都会抹掉用户的收藏。
                val sentence = data.toDomain()
                val existing = sentenceDao.getSentenceById(data.id)
                val createdAt = existing?.createdAt ?: System.currentTimeMillis()
                val isFavorite = existing?.isFavorite ?: false
                sentenceDao.insert(
                    sentence.copy(createdAt = createdAt, isFavorite = isFavorite).toEntity()
                )

                // 返回本次从网络取回的句子。
                // 库里的收藏等本地状态不在返回值里 —— 它们由
                // getSentenceByIdFlow 的订阅流回填到 UI，
                // 与此前主屏自行把 DTO 映射成实体时的效果一致。
                Result.success(sentence.copy(createdAt = createdAt))
            } else {
                // 如果API返回错误，返回错误信息
                Result.failure(SentenceRequestException(response.errMessage))
            }
        } catch (e: Exception) {
            // 网络请求失败，返回错误
            Result.failure(e)
        }
    }

    /**
     * 获取用户Token
     * 如果没有则请求新的Token
     */
    private suspend fun getOrCreateToken(): String = withContext(ioDispatcher) {
        var token = DataStoreManager.getToken(context)

        token.ifEmpty {
            try {
                val response = apiService.getToken()
                if (response.isSuccess) {
                    token = response.data
                    DataStoreManager.saveToken(context, token)
                    token
                } else {
                    ""
                }
            } catch (e: Exception) {
                ""
            }
        }
    }

    override fun getAllSentences(): Flow<List<Sentence>> =
        sentenceDao.getAllSentences().map { list -> list.map { it.toDomain() } }

    override suspend fun getSentenceById(id: String): Sentence? = withContext(ioDispatcher) {
        sentenceDao.getSentenceById(id)?.toDomain()
    }

    override fun getSentenceByIdFlow(id: String): Flow<Sentence?> =
        sentenceDao.getSentenceByIdFlow(id).map { it?.toDomain() }

    override suspend fun getSentenceCount(): Int = withContext(ioDispatcher) {
        sentenceDao.getCount()
    }

    override suspend fun deleteSentence(id: String) = withContext(ioDispatcher) {
        sentenceDao.deleteById(id)
        // 删掉的正是「当前诗」时，指针不能悬空 ——
        // 小组件与首页都按这个 id 去库里取，查不到就会各自回落到别处
        // （小组件退回内置默认句、首页重新去联网拉）。
        // 与 clearAllHistory / HistoryCleaner 一样，这里把指针一并清掉。
        if (widgetCache.getCurrentSentenceId() == id) {
            widgetCache.saveCurrentSentenceId("")
        }
    }

    override suspend fun clearAllHistory() = withContext(ioDispatcher) {
        // 当前诗留下 —— 小组件与首页正指着它
        sentenceDao.deleteAllExcept(widgetCache.getCurrentSentenceId())
    }

    override suspend fun getRandomSentenceFromHistory(excludingId: String?): Sentence? =
        withContext(ioDispatcher) {
            if (excludingId == null) {
                sentenceDao.getRandomSentence()?.toDomain()
            } else {
                (sentenceDao.getRandomSentenceExcluding(excludingId) ?: sentenceDao.getRandomSentence())
                    ?.toDomain()
            }
        }

    override suspend fun updateFavorite(id: String, isFavorite: Boolean) =
        withContext(ioDispatcher) {
            sentenceDao.updateFavorite(id, isFavorite)
        }
}
