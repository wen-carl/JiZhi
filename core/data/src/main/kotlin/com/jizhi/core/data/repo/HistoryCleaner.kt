package com.jizhi.core.data.repo

import com.jizhi.core.data.db.SentenceDao
import com.jizhi.core.data.di.IoDispatcher
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.model.HistoryKeepCountOptions
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 历史记录清理
 *
 * Room 表原本无上限增长（`deleteOldData` 定义了却从未被调用），
 * 这里按用户设置的保留条数裁剪。
 *
 * 原先是 `object` + 静态方法，里面自己 `JiZhiDatabase.getInstance(context)`
 * 拿 DAO —— 既拿不到注入的调度器（测试无法控制时序），
 * 又绕过了 DI 图。改成注入 DAO 与调度器的普通类。
 */
@Singleton
class HistoryCleaner @Inject constructor(
    private val sentenceDao: SentenceDao,
    private val widgetCache: WidgetCache,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {

    /**
     * 按保留条数裁剪历史记录
     *
     * @param keepCount 保留条数，<= 0 表示永久保留（不做清理）
     */
    suspend fun clean(keepCount: Int) = withContext(ioDispatcher) {
        val effective = HistoryKeepCountOptions.effectiveCount(keepCount)
        if (effective == Int.MAX_VALUE) return@withContext

        // 当前诗不裁 —— 它的 createdAt 可能是旧的，但小组件与首页正指着它
        sentenceDao.deleteOldData(effective, widgetCache.getCurrentSentenceId())
    }
}
