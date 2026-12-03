package com.jizhi.core.data.di

import com.jizhi.core.data.BuildConfig
import com.jizhi.core.data.DataConstants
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
import javax.inject.Singleton

/**
 * Hilt 网络模块
 * 提供 API 服务和网络客户端
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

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
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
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
}
