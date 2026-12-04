package com.jizhi.ui.setting

import android.app.Application
import androidx.work.Configuration

/**
 * 设置页单元测试专用 Application
 *
 * 真机上的 [com.jizhi.JiZhiApplication] 在 `onCreate` 里会异步加载一次主题配置
 * （[com.jizhi.ui.theme.ThemeManager.load]）。那次加载读的是 DataStore 里的持久化值，
 * 会把内存里的主题覆盖回去 —— 在单元测试里它可能落在断言之后，
 * 让「切换主题模式」这条用例时好时坏。
 *
 * 这里换成一个「什么都不做」的 Application：单元测试只关心 ViewModel 本身，
 * 不需要应用启动时的副作用。
 *
 * WorkManager 需要 Application 实现 [Configuration.Provider] 才能按需初始化
 * （本项目在清单里禁用了默认的 WorkManagerInitializer），所以保留这个实现。
 */
class SettingTestApplication : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.ERROR)
            .build()
}
