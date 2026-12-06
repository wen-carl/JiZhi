package com.jizhi.core.data.di

import android.content.Context
import com.jizhi.core.data.db.SentenceDao
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.remote.JinrishiciApiService
import com.jizhi.core.data.repo.DefaultSentenceRepository
import com.jizhi.core.data.repo.SentenceRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

/**
 * Hilt Repository 模块
 * 提供 Repository 实例
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    /**
     * 提供 SentenceRepository
     */
    @Provides
    @Singleton
    fun provideSentenceRepository(
        @ApplicationContext context: Context,
        sentenceDao: SentenceDao,
        apiService: JinrishiciApiService,
        widgetCache: WidgetCache,
        @IoDispatcher ioDispatcher: CoroutineDispatcher
    ): SentenceRepository {
        return DefaultSentenceRepository(context, sentenceDao, apiService, widgetCache, ioDispatcher)
    }
}
