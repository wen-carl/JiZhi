package com.jizhi.core.data.prefs

import android.content.Context
import android.graphics.Typeface
import com.jizhi.core.data.di.IoDispatcher
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.FontOptions
import com.jizhi.core.model.HistoryKeepCountOptions
import com.jizhi.core.model.LineBreakMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [WidgetPreferences] 的 DataStore 实现
 *
 * 所有设置均为**全局一份** —— 用户只有一个 App、一套偏好，
 * 多个桌面小组件实例共用同一份配置。
 */
@Singleton
class DefaultWidgetPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
    // 默认值让手工构造（小组件组件、测试）无需关心调度器；
    // Hilt 注入时会用 @IoDispatcher 绑定替换它。
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : WidgetPreferences {

    // ==================== 换行模式 ====================

    override fun getLineBreakModeFlow(): Flow<LineBreakMode> =
        DataStoreManager.getLineBreakModeFlow(context).map { LineBreakMode.fromValue(it) }

    override suspend fun getLineBreakMode(): LineBreakMode = withContext(ioDispatcher) {
        LineBreakMode.fromValue(DataStoreManager.getLineBreakMode(context))
    }

    override suspend fun saveLineBreakMode(mode: LineBreakMode) = withContext(ioDispatcher) {
        DataStoreManager.saveLineBreakMode(context, mode.value)
    }

    // ==================== 颜色 ====================

    override fun getWidgetBackgroundColorFlow(): Flow<Int> =
        DataStoreManager.getWidgetBackgroundColorFlow(context).map { it.toInt() }

    override suspend fun getWidgetBackgroundColor(): Int = withContext(ioDispatcher) {
        DataStoreManager.getWidgetBackgroundColor(context).toInt()
    }

    override suspend fun saveWidgetBackgroundColor(color: Int) = withContext(ioDispatcher) {
        DataStoreManager.saveWidgetBackgroundColor(context, color.toLong())
    }

    override fun getWidgetTextColorFlow(): Flow<Int> =
        DataStoreManager.getWidgetTextColorFlow(context).map { it.toInt() }

    override suspend fun getWidgetTextColor(): Int = withContext(ioDispatcher) {
        DataStoreManager.getWidgetTextColor(context).toInt()
    }

    override suspend fun saveWidgetTextColor(color: Int) = withContext(ioDispatcher) {
        DataStoreManager.saveWidgetTextColor(context, color.toLong())
    }

    // ==================== 字号 ====================

    override fun getWidgetTextSizeFlow(): Flow<Int> = DataStoreManager.getWidgetTextSizeFlow(context)

    override suspend fun getWidgetTextSize(): Int = withContext(ioDispatcher) {
        DataStoreManager.getWidgetTextSize(context)
    }

    override suspend fun saveWidgetTextSize(size: Int) = withContext(ioDispatcher) {
        DataStoreManager.saveWidgetTextSize(context, size)
    }

    // ==================== 字体 ====================

    override fun getSelectedFontIdFlow(): Flow<String> = DataStoreManager.getSelectedFontIdFlow(context)

    override suspend fun getSelectedFontId(): String = withContext(ioDispatcher) {
        DataStoreManager.getSelectedFontId(context)
    }

    override suspend fun saveSelectedFontId(fontId: String) = withContext(ioDispatcher) {
        DataStoreManager.saveSelectedFontId(context, fontId)
    }

    override suspend fun getSelectedFontOption(): FontOption =
        getOptionById(getSelectedFontId()) ?: FontOption("serif", "serif")

    /**
     * 订阅当前选中的字体
     *
     * 供应用级字体下发使用 —— 设置里换了字体，这里立即发出新值。
     */
    override fun getSelectedFontOptionFlow(): Flow<FontOption> =
        combine(
            getSelectedFontIdFlow(),
            DataStoreManager.getCustomFontPathsFlow(context)
        ) { fontId, paths ->
            val all = FontOptions.systemFonts + paths.mapIndexed { index, path ->
                val fileName = path.substringAfterLast("/").substringBeforeLast(".")
                FontOption(
                    id = "custom_$index",
                    fontFamily = path,
                    isCustom = true,
                    fontPath = path
                )
            }
            all.find { it.id == fontId } ?: FontOption("serif", "serif")
        }

    override suspend fun getCustomFontPaths(): List<String> = withContext(ioDispatcher) {
        DataStoreManager.getCustomFontPaths(context)
    }

    override suspend fun addCustomFontPath(fontPath: String) = withContext(ioDispatcher) {
        DataStoreManager.addCustomFontPath(context, fontPath)
    }

    override suspend fun removeCustomFontPath(fontPath: String) = withContext(ioDispatcher) {
        DataStoreManager.removeCustomFontPath(context, fontPath)
    }

    override suspend fun getAllOptions(): List<FontOption> = withContext(ioDispatcher) {
        val customFonts = DataStoreManager.getCustomFontPaths(context).mapIndexed { index, path ->
            FontOption(
                id = "custom_$index",
                fontFamily = path,
                isCustom = true,
                fontPath = path
            )
        }
        FontOptions.systemFonts + customFonts
    }

    override suspend fun getOptionById(id: String): FontOption? = getAllOptions().find { it.id == id }

    // ==================== 更新频率 ====================

    override fun getUpdateIntervalHoursFlow(): Flow<Float> =
        DataStoreManager.getUpdateIntervalHoursFlow(context)

    override suspend fun getUpdateIntervalHours(): Float = withContext(ioDispatcher) {
        DataStoreManager.getUpdateIntervalHours(context)
    }

    override suspend fun saveUpdateIntervalHours(hours: Float) = withContext(ioDispatcher) {
        DataStoreManager.saveUpdateIntervalHours(context, hours)
    }

    // ==================== 历史保留条数 ====================

    override fun getHistoryKeepCountFlow(): Flow<Int> = DataStoreManager.getHistoryKeepCountFlow(context)

    override suspend fun getHistoryKeepCount(): Int = withContext(ioDispatcher) {
        DataStoreManager.getHistoryKeepCount(context)
    }

    override suspend fun saveHistoryKeepCount(count: Int) = withContext(ioDispatcher) {
        DataStoreManager.saveHistoryKeepCount(context, count)
    }

    /** 默认保留条数 */
    override val defaultHistoryKeepCount: Int get() = HistoryKeepCountOptions.DEFAULT

    // ==================== Typeface ====================

    /**
     * 构造 Typeface
     *
     * 自定义字体走文件路径；系统字体走字族名。
     */
    override fun getTypeface(fontOption: FontOption?): Typeface =
        if (fontOption?.isCustom == true && fontOption.fontPath != null) {
            try {
                Typeface.createFromFile(fontOption.fontPath)
            } catch (e: Exception) {
                Typeface.DEFAULT
            }
        } else {
            when (fontOption?.fontFamily) {
                "sans-serif" -> Typeface.SANS_SERIF
                "serif" -> Typeface.SERIF
                "monospace" -> Typeface.MONOSPACE
                else -> Typeface.DEFAULT
            }
        }
}
