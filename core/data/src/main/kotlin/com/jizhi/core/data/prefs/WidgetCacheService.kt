package com.jizhi.core.data.prefs

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 小组件缓存与 Token 存取
 *
 * 此前这些能力散落在一个手写的 Retrofit object（`JinrishiciClient`）里，
 * 那里的 Retrofit/OkHttp 实例其实是死代码 —— 真正的网络请求一律走
 * Hilt 注入的 `JinrishiciApiService`。
 *
 * 这里只保留 DataStore 读写。
 * Glance 小组件无法使用 Hilt 注入，因此本类既能由 Hilt 注入，
 * 也能直接 `WidgetCache(context)` 实例化。
 */
@Singleton
class WidgetCache @Inject constructor(
    @ApplicationContext private val context: Context
) {

    // ==================== Token ====================

    suspend fun getSavedToken(): String = DataStoreManager.getToken(context)

    suspend fun saveToken(token: String) = DataStoreManager.saveToken(context, token)

    suspend fun clearToken() = DataStoreManager.clearToken(context)

    // ==================== 小组件今日缓存 ====================

    suspend fun saveTodaySentence(
        id: String = "",
        content: String,
        originContentList: List<String> = emptyList(),
        translateList: List<String> = emptyList(),
        title: String = "",
        dynasty: String = "",
        author: String = "",
        isFavorite: Boolean = false
    ) = DataStoreManager.saveTodaySentenceForWidget(
        context = context,
        id = id,
        content = content,
        originContentList = originContentList,
        translateList = translateList,
        title = title,
        dynasty = dynasty,
        author = author,
        isFavorite = isFavorite
    )

    /** 读取小组件当前展示的句子详情 */
    suspend fun getSentenceDetail(): WidgetSentenceData? =
        DataStoreManager.getWidgetSentenceDetail(context)

    /** 读取小组件渲染所需的最小数据集 */
    suspend fun getCacheData(): WidgetCacheData =
        DataStoreManager.getWidgetCacheData(context)

    /** 更新收藏状态 */
    suspend fun updateFavorite(isFavorite: Boolean) =
        DataStoreManager.updateWidgetFavorite(context, isFavorite)
}
