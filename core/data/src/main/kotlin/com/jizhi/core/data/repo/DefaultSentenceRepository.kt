package com.jizhi.core.data.repo

import android.content.Context
import com.jizhi.core.data.db.SentenceDao
import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.data.prefs.DataStoreManager
import com.jizhi.core.data.remote.JinrishiciApiService
import com.jizhi.core.data.remote.SentenceResponse
import com.jizhi.core.data.remote.toEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 诗句数据仓库实现
 *
 * 整合网络请求与本地数据库操作。
 */
@Singleton
class DefaultSentenceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sentenceDao: SentenceDao,
    private val apiService: JinrishiciApiService
) : SentenceRepository {

    override suspend fun getTodaySentence(): Result<SentenceResponse> = withContext(Dispatchers.IO) {
        try {
            val token = getOrCreateToken()
            val response = apiService.getSentence(token)

            if (response.status == "success" && response.data != null) {
                // 保存到数据库。
                // insert 是 REPLACE 语义，会删旧行再插新行 ——
                // 必须先取出旧行，把收藏标记与原 createdAt 带过来，
                // 否则每次拉取今日句都会抹掉用户的收藏。
                val data = response.data!!
                val existing = sentenceDao.getSentenceById(data.id)
                val entity = data.toEntity().copy(
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    isFavorite = existing?.isFavorite ?: false
                )
                sentenceDao.insert(entity)

                Result.success(response)
            } else {
                // 如果API返回错误，返回错误信息
                Result.failure(Exception(response.errMessage ?: "获取诗句失败"))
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
    private suspend fun getOrCreateToken(): String = withContext(Dispatchers.IO) {
        var token = DataStoreManager.getToken(context)

        token.ifEmpty {
            try {
                val response = apiService.getToken()
                if (response.status == "success") {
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

    override fun getAllSentences(): Flow<List<SentenceEntity>> =
        sentenceDao.getAllSentences()

    override suspend fun getSentenceById(id: String): SentenceEntity? = withContext(Dispatchers.IO) {
        sentenceDao.getSentenceById(id)
    }

    override fun getSentenceByIdFlow(id: String): Flow<SentenceEntity?> =
        sentenceDao.getSentenceByIdFlow(id)

    override suspend fun getSentenceCount(): Int = withContext(Dispatchers.IO) {
        sentenceDao.getCount()
    }

    override suspend fun deleteSentence(id: String) = withContext(Dispatchers.IO) {
        sentenceDao.deleteById(id)
    }

    override suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        sentenceDao.deleteAll()
    }

    override suspend fun getRandomSentenceFromHistory(): SentenceEntity? =
        withContext(Dispatchers.IO) {
            sentenceDao.getRandomSentence()
        }

    override suspend fun getRandomSentenceFromHistoryExcluding(excludeId: String): SentenceEntity? =
        withContext(Dispatchers.IO) {
            sentenceDao.getRandomSentenceExcluding(excludeId) ?: sentenceDao.getRandomSentence()
        }

    override suspend fun updateFavorite(id: String, isFavorite: Boolean) =
        withContext(Dispatchers.IO) {
            sentenceDao.updateFavorite(id, isFavorite)
        }

}
