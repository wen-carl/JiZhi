package com.jizhi

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.jizhi.core.data.prefs.DataStoreManager
import com.jizhi.ui.theme.ThemeManager
import com.jizhi.worker.SentenceUpdateWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class JiZhiApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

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
        CoroutineScope(Dispatchers.IO).launch {
            val intervalHours = DataStoreManager.getUpdateIntervalHours(this@JiZhiApplication)
            if (intervalHours > 0) {
                SentenceUpdateWorker.scheduleUpdate(this@JiZhiApplication, intervalHours)
            }
        }
    }
}
