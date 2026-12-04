package com.jizhi.core.data.di

import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.core.data.prefs.WidgetPreferences
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt 偏好模块
 *
 * 把 [WidgetPreferences] 接口绑定到 DataStore 版实现 [DefaultWidgetPreferences]。
 * 上层只认接口，单元测试才能换成内存版假实现。
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {

    @Binds
    @Singleton
    abstract fun bindWidgetPreferences(impl: DefaultWidgetPreferences): WidgetPreferences
}
