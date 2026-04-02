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
import com.jizhi.data.local.JiZhiDatabase
import com.jizhi.data.local.SentenceEntity
import com.jizhi.data.remote.JinrishiciApiService
import com.jizhi.data.remote.JinrishiciClient
import com.jizhi.data.remote.SentenceData
import com.jizhi.widget.glance.SentenceGlanceWidget
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@HiltWorker
class SentenceUpdateWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val apiService: JinrishiciApiService
) : CoroutineWorker(context.applicationContext, workerParams) {

    companion object {
        fun scheduleUpdate(context: Context, intervalHours: Float) {
            if (intervalHours <= 0) {
                WorkManager.getInstance(context).cancelUniqueWork(Constants.WORK_NAME)
                return
            }

            val workRequest = PeriodicWorkRequestBuilder<SentenceUpdateWorker>(
                intervalHours.toLong(),
                TimeUnit.HOURS,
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
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun fetchAndUpdateFromNetwork(): Result {
        try {
            var token = JinrishiciClient.getSavedToken(context)

            if (token.isEmpty()) {
                val tokenResponse = apiService.getToken()
                if (tokenResponse.status == "success") {
                    token = tokenResponse.data
                    JinrishiciClient.saveToken(context, token)
                } else {
                    return Result.retry()
                }
            }

            val response = apiService.getSentence(token)
            if (response.status == "success" && response.data != null) {
                val data = response.data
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

        JinrishiciClient.saveTodaySentenceForWidget(
            context = context,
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
            createdAt = System.currentTimeMillis(),
            isFavorite = false,
            isFromWidget = false
        )

        dao.insert(entity)
    }

    private suspend fun handleOfflineCase(): Result {
        val offlineSentence = getRandomSentenceFromRoom()

        if (offlineSentence != null) {
            JinrishiciClient.saveTodaySentenceForWidget(
                context = context,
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
