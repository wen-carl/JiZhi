package com.jizhi.core.data.repo

import android.content.Context
import com.jizhi.core.data.db.JiZhiDatabase
import com.jizhi.core.model.HistoryKeepCountOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 历史记录清理
 *
 * Room 表原本无上限增长（`deleteOldData` 定义了却从未被调用），
 * 这里按用户设置的保留条数裁剪。
 */
object HistoryCleaner {

    /**
     * 按保留条数裁剪历史记录
     *
     * @param keepCount 保留条数，<= 0 表示永久保留（不做清理）
     */
    suspend fun clean(context: Context, keepCount: Int) = withContext(Dispatchers.IO) {
        val effective = HistoryKeepCountOptions.effectiveCount(keepCount)
        if (effective == Int.MAX_VALUE) return@withContext

        val database = JiZhiDatabase.getInstance(context)
        database.sentenceDao().deleteOldData(effective)
    }
}
