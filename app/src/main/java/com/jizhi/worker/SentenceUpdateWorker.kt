package com.jizhi.worker

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.jizhi.Constants
import com.jizhi.core.data.db.JiZhiDatabase
import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.data.remote.JinrishiciApiService
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.remote.SentenceData
import com.jizhi.core.model.UpdateIntervalOptions
import com.jizhi.widget.glance.SentenceGlanceWidget
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.repo.HistoryCleaner

@HiltWorker
class SentenceUpdateWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val apiService: JinrishiciApiService,
    private val widgetCache: WidgetCache,
    private val widgetPreferences: WidgetPreferences
) : CoroutineWorker(context.applicationContext, workerParams) {

    companion object {
        fun scheduleUpdate(context: Context, intervalHours: Float) {
            if (intervalHours <= 0) {
                WorkManager.getInstance(context).cancelUniqueWork(Constants.WORK_NAME)
                return
            }

            val workRequest = PeriodicWorkRequestBuilder<SentenceUpdateWorker>(
                UpdateIntervalOptions.toMinutes(intervalHours).toLong(),
                TimeUnit.MINUTES,
                15,
                TimeUnit.MINUTES
            )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    Constants.WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    workRequest
                )
        }

        fun cancelUpdate(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(Constants.WORK_NAME)
        }

        fun executeNow(context: Context) {
            val workRequest = OneTimeWorkRequestBuilder<SentenceUpdateWorker>()
                .build()

            WorkManager.getInstance(context).enqueue(workRequest)
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (isNetworkAvailable()) {
            fetchAndUpdateFromNetwork()
        } else {
            handleOfflineCase()
        }
    }

    private fun isNetworkAvailable(): Boolean {
        // 用 getSystemService(Class) 重载（API 23+）而不是强转：
        // 定制 ROM 上该服务可能不可用，强转会抛 ClassCastException 直接崩在 doWork 里
        val connectivityManager =
            context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun fetchAndUpdateFromNetwork(): Result {
        try {
            var token = widgetCache.getSavedToken()

            if (token.isEmpty()) {
                val tokenResponse = apiService.getToken()
                if (tokenResponse.status == "success") {
                    token = tokenResponse.data
                    widgetCache.saveToken(token)
                } else {
                    return Result.retry()
                }
            }

            val response = apiService.getSentence(token)
            val data = response.data
            if (response.status == "success" && data != null) {
                saveToDataStoreCache(data)
                saveToRoomHistory(data)
                sendWidgetUpdateBroadcast(context)
                return Result.success()
            } else {
                return Result.retry()
            }
        } catch (e: Exception) {
            return handleOfflineCase()
        }
    }

    private suspend fun saveToDataStoreCache(data: SentenceData) {
        val origin = data.origin
        val cleanDynasty = (origin?.dynasty ?: "-").removeSuffix("代")

        widgetCache.saveTodaySentence(
            id = data.id,
            content = data.content,
            originContentList = origin?.content ?: emptyList(),
            translateList = origin?.translate ?: emptyList(),
            title = origin?.title ?: "诗词",
            dynasty = cleanDynasty,
            author = origin?.author ?: "未知"
        )
    }

    private suspend fun saveToRoomHistory(data: SentenceData) {
        val database = JiZhiDatabase.getInstance(context)
        val dao = database.sentenceDao()

        // 定时任务会反复拉到同一句。若直接 REPLACE，用户的收藏标记会被抹掉，
        // createdAt 也会被刷新到最新，从而挤掉历史保留窗口里的旧记录。
        val existing = dao.getSentenceById(data.id)

        val entity = SentenceEntity(
            id = data.id,
            content = data.content,
            originContentList = data.origin?.content ?: emptyList(),
            translateList = data.origin?.translate ?: emptyList(),
            popularity = data.popularity,
            title = data.origin?.title ?: "",
            dynasty = data.origin?.dynasty ?: "",
            author = data.origin?.author ?: "",
            matchTags = data.matchTags?.joinToString(",") ?: "",
            recommendedReason = data.recommendedReason,
            cacheAt = data.cacheAt,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            isFavorite = existing?.isFavorite ?: false
        )

        dao.insert(entity)

        // 按用户设置裁剪历史记录，避免无限增长
        val keepCount = widgetPreferences.getHistoryKeepCount()
        HistoryCleaner.clean(context, keepCount)
    }

    private suspend fun handleOfflineCase(): Result {
        val offlineSentence = getRandomSentenceFromRoom()

        if (offlineSentence != null) {
            widgetCache.saveTodaySentence(
                id = offlineSentence.id,
                content = offlineSentence.content,
                originContentList = offlineSentence.originContentList,
                translateList = offlineSentence.translateList,
                title = offlineSentence.title,
                dynasty = offlineSentence.dynasty.removeSuffix("代"),
                author = offlineSentence.author
            )
            sendWidgetUpdateBroadcast(context)
            return Result.success()
        }

        return if (runAttemptCount < 3) {
            Result.retry()
        } else {
            Result.failure()
        }
    }

    private suspend fun getRandomSentenceFromRoom(): SentenceEntity? {
        val database = JiZhiDatabase.getInstance(context)
        val dao = database.sentenceDao()
        return dao.getRandomSentence()
    }

    private suspend fun sendWidgetUpdateBroadcast(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(SentenceGlanceWidget::class.java)
        glanceIds.forEach { glanceId ->
            SentenceGlanceWidget().update(context, glanceId)
        }
    }
}
