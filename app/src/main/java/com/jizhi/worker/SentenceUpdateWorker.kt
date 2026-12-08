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
import com.jizhi.core.data.db.SentenceDao
import com.jizhi.core.data.db.toDomain
import com.jizhi.core.data.db.toEntity
import com.jizhi.core.data.di.IoDispatcher
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.remote.JinrishiciApiService
import com.jizhi.core.data.remote.SentenceData
import com.jizhi.core.data.remote.isSuccess
import com.jizhi.core.data.remote.successData
import com.jizhi.core.data.remote.toDomain
import com.jizhi.core.data.repo.HistoryCleaner
import com.jizhi.core.model.Sentence
import com.jizhi.core.model.UpdateIntervalOptions
import com.jizhi.widget.glance.SentenceGlanceWidget
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@HiltWorker
class SentenceUpdateWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val apiService: JinrishiciApiService,
    private val widgetCache: WidgetCache,
    private val widgetPreferences: WidgetPreferences,
    private val sentenceDao: SentenceDao,
    private val historyCleaner: HistoryCleaner,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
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

    override suspend fun doWork(): Result = withContext(ioDispatcher) {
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
                if (tokenResponse.isSuccess) {
                    token = tokenResponse.data
                    widgetCache.saveToken(token)
                } else {
                    return Result.retry()
                }
            }

            val response = apiService.getSentence(token)
            val data = response.successData
            if (data != null) {
                // 顺序有讲究：
                // 先落库（小组件渲染时要能按 id 查到这一行），
                // 再更新指针（裁剪时当前诗要靠它豁免），
                // 最后才刷新小组件 —— 它渲染时读的就是这个指针。
                saveToRoomHistory(data)
                saveCurrentSentenceId(data.id)
                historyCleaner.clean(widgetPreferences.getHistoryKeepCount())
                sendWidgetUpdateBroadcast(context)
                return Result.success()
            } else {
                return Result.retry()
            }
        } catch (e: Exception) {
            return handleOfflineCase()
        }
    }

    /**
     * 记录「当前诗」
     *
     * 只记 id —— 诗的正文由 Room 持有（saveToRoomHistory 已落库），
     * 小组件与首页都按这个指针去库里取。
     */
    private suspend fun saveCurrentSentenceId(id: String) {
        widgetCache.saveCurrentSentenceId(id)
    }

    private suspend fun saveToRoomHistory(data: SentenceData) {
        val dao = sentenceDao

        // 定时任务会反复拉到同一句。若直接 REPLACE，用户的收藏标记会被抹掉，
        // createdAt 也会被刷新到最新，从而挤掉历史保留窗口里的旧记录。
        val existing = dao.getSentenceById(data.id)

        // 复用统一映射 —— 否则 Worker 写入的朝代带「代」字（【宋代】）
        // 而 App 内拉取的是【宋】，同一首诗在历史列表里会显示两种写法
        val sentence = data.toDomain().copy(
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            isFavorite = existing?.isFavorite ?: false
        )

        dao.insert(sentence.toEntity())
    }

    private suspend fun handleOfflineCase(): Result {
        val offlineSentence = getRandomSentenceFromRoom()

        if (offlineSentence != null) {
            saveCurrentSentenceId(offlineSentence.id)
            sendWidgetUpdateBroadcast(context)
            return Result.success()
        }

        return if (runAttemptCount < 3) {
            Result.retry()
        } else {
            Result.failure()
        }
    }

    private suspend fun getRandomSentenceFromRoom(): Sentence? =
        sentenceDao.getRandomSentence()?.toDomain()

    private suspend fun sendWidgetUpdateBroadcast(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(SentenceGlanceWidget::class.java)
        glanceIds.forEach { glanceId ->
            SentenceGlanceWidget().update(context, glanceId)
        }
    }
}
