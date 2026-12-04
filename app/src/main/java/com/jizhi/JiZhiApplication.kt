package com.jizhi

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.jizhi.core.data.di.IoDispatcher
import com.jizhi.core.data.prefs.DataStoreManager
import com.jizhi.ui.theme.ThemeManager
import com.jizhi.worker.SentenceUpdateWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class JiZhiApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    /**
     * 应用级协程作用域
     *
     * 绑定 SupervisorJob —— 一个子任务失败不会连带取消其他任务。
     * 作用域随进程结束而失效，不需要（也无法在真机上）手动取消。
     */
    private val applicationScope: CoroutineScope by lazy {
        CoroutineScope(SupervisorJob() + ioDispatcher)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        LocaleManager.init(this)
        // 尽早加载主题配置，避免首帧闪一下默认配色
        ThemeManager.load(this)
        schedulePeriodicWork()
    }

    private fun schedulePeriodicWork() {
        applicationScope.launch {
            val intervalHours = DataStoreManager.getUpdateIntervalHours(this@JiZhiApplication)
            if (intervalHours > 0) {
                SentenceUpdateWorker.scheduleUpdate(this@JiZhiApplication, intervalHours)
            }
        }
    }
}
