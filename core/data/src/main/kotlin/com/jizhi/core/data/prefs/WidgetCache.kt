package com.jizhi.core.data.prefs

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 「当前诗」指针与 Token 存取
 *
 * 此前这些能力散落在一个手写的 Retrofit object（`JinrishiciClient`）里，
 * 那里的 Retrofit/OkHttp 实例其实是死代码 —— 真正的网络请求一律走
 * Hilt 注入的 `JinrishiciApiService`。
 *
 * 这里只保留 DataStore 读写。
 * Glance 小组件无法使用 Hilt 注入，因此本类既能由 Hilt 注入，
 * 也能直接 `WidgetCache(context)` 实例化。
 *
 * 注意这里**没有诗的正文** —— 诗与收藏状态都在 Room 里，
 * 本类只存「当前指向哪一条」的 id 指针。
 */
@Singleton
class WidgetCache @Inject constructor(
    @ApplicationContext private val context: Context
) {

    // ==================== Token ====================

    suspend fun getSavedToken(): String = DataStoreManager.getToken(context)

    suspend fun saveToken(token: String) = DataStoreManager.saveToken(context, token)

    suspend fun clearToken() = DataStoreManager.clearToken(context)

    // ==================== 当前诗 ====================

    /**
     * 记录「当前诗」的 id
     *
     * 只存 id —— 诗的正文与收藏状态一律以 Room 为准。
     * 小组件与首页都按这个指针去库里取诗，因此两边显示的永远是同一首。
     */
    suspend fun saveCurrentSentenceId(id: String) =
        DataStoreManager.saveCurrentSentenceId(context, id)

    /**
     * 读取「当前诗」的 id
     *
     * 空串表示还没有当前诗 —— 首次安装、用户清过历史都可能是这个状态。
     */
    suspend fun getCurrentSentenceId(): String =
        DataStoreManager.getCurrentSentenceId(context)
}
