package com.jizhi.core.data.di

import com.jizhi.core.data.BuildConfig
import com.jizhi.core.data.DataConstants
import com.jizhi.core.data.remote.GitHubReleaseApiService
import com.jizhi.core.data.remote.JinrishiciApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * GitHub Retrofit 实例的限定符
 *
 * 数据层里有两个 Retrofit —— 一个给今日诗词 API，一个给 GitHub。
 * 它们的 baseUrl 不同，不加限定符的话 Dagger 分不清谁是谁。
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GitHubRetrofit

/**
 * Hilt 网络模块
 * 提供 API 服务和网络客户端
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    /** 今日诗词 API 的超时时间（秒） */
    private const val POETRY_TIMEOUT_SECONDS = 30L

    /** GitHub API 的超时时间（秒）—— 检查更新只拉一个小 JSON，不必久等 */
    private const val GITHUB_TIMEOUT_SECONDS = 10L

    /**
     * 序列化配置
     *
     * ignoreUnknownKeys：接口新增字段时不应导致解析失败。
     */
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    /**
     * 提供 OkHttpClient
     *
     * 日志级别按构建类型区分：Release 不打请求体，
     * 否则正式包会把完整响应内容写进 logcat。
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(POETRY_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(POETRY_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(POETRY_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    /**
     * 提供 Retrofit 实例
     */
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(DataConstants.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    /**
     * 提供 API 服务
     */
    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): JinrishiciApiService {
        return retrofit.create(JinrishiciApiService::class.java)
    }

    /**
     * GitHub Retrofit 实例
     *
     * 与今日诗词 API 的 baseUrl 不同，所以要单独一个实例。
     *
     * 客户端也单独建一个：检查更新只是拉一个小 JSON，10 秒超时足够，
     * 不该让用户在「检查更新」上干等 30 秒，也不该跟诗词 API 共用连接池。
     */
    @Provides
    @Singleton
    @GitHubRetrofit
    fun provideGitHubRetrofit(): Retrofit {
        val client = OkHttpClient.Builder()
            .connectTimeout(GITHUB_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(GITHUB_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(DataConstants.GITHUB_RELEASE_API_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    /**
     * 提供 GitHub Release 查询服务
     */
    @Provides
    @Singleton
    fun provideGitHubReleaseApiService(
        @GitHubRetrofit retrofit: Retrofit
    ): GitHubReleaseApiService {
        return retrofit.create(GitHubReleaseApiService::class.java)
    }
}
