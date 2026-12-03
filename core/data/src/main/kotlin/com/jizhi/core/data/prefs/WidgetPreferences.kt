package com.jizhi.core.data.prefs

import android.content.Context
import android.graphics.Typeface
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.FontOptions
import com.jizhi.core.model.HistoryKeepCountOptions
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.WidgetColors
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 用户设置读写
 *
 * 所有设置均为**全局一份** —— 用户只有一个 App、一套偏好，
 * 多个桌面小组件实例共用同一份配置。
 */
@Singleton
class WidgetPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        val BACKGROUND_COLORS = WidgetColors.BACKGROUND_COLORS
        val TEXT_COLORS = WidgetColors.TEXT_COLORS
    }

    // ==================== 换行模式 ====================

    fun getLineBreakModeFlow(): Flow<LineBreakMode> =
        DataStoreManager.getLineBreakModeFlow(context).map { LineBreakMode.fromValue(it) }

    suspend fun getLineBreakMode(): LineBreakMode = withContext(Dispatchers.IO) {
        LineBreakMode.fromValue(DataStoreManager.getLineBreakMode(context))
    }

    suspend fun saveLineBreakMode(mode: LineBreakMode) = withContext(Dispatchers.IO) {
        DataStoreManager.saveLineBreakMode(context, mode.value)
    }

    // ==================== 颜色 ====================

    fun getWidgetBackgroundColorFlow(): Flow<Int> =
        DataStoreManager.getWidgetBackgroundColorFlow(context).map { it.toInt() }

    suspend fun getWidgetBackgroundColor(): Int = withContext(Dispatchers.IO) {
        DataStoreManager.getWidgetBackgroundColor(context).toInt()
    }

    suspend fun saveWidgetBackgroundColor(color: Int) = withContext(Dispatchers.IO) {
        DataStoreManager.saveWidgetBackgroundColor(context, color.toLong())
    }

    fun getWidgetTextColorFlow(): Flow<Int> =
        DataStoreManager.getWidgetTextColorFlow(context).map { it.toInt() }

    suspend fun getWidgetTextColor(): Int = withContext(Dispatchers.IO) {
        DataStoreManager.getWidgetTextColor(context).toInt()
    }

    suspend fun saveWidgetTextColor(color: Int) = withContext(Dispatchers.IO) {
        DataStoreManager.saveWidgetTextColor(context, color.toLong())
    }

    // ==================== 字号 ====================

    fun getWidgetTextSizeFlow(): Flow<Int> = DataStoreManager.getWidgetTextSizeFlow(context)

    suspend fun getWidgetTextSize(): Int = withContext(Dispatchers.IO) {
        DataStoreManager.getWidgetTextSize(context)
    }

    suspend fun saveWidgetTextSize(size: Int) = withContext(Dispatchers.IO) {
        DataStoreManager.saveWidgetTextSize(context, size)
    }

    // ==================== 字体 ====================

    fun getSelectedFontIdFlow(): Flow<String> = DataStoreManager.getSelectedFontIdFlow(context)

    suspend fun getSelectedFontId(): String = withContext(Dispatchers.IO) {
        DataStoreManager.getSelectedFontId(context)
    }

    suspend fun saveSelectedFontId(fontId: String) = withContext(Dispatchers.IO) {
        DataStoreManager.saveSelectedFontId(context, fontId)
    }

    suspend fun getSelectedFontOption(): FontOption =
        getOptionById(getSelectedFontId()) ?: FontOption("serif", "衬线体", "serif")

    /**
     * 订阅当前选中的字体
     *
     * 供应用级字体下发使用 —— 设置里换了字体，这里立即发出新值。
     */
    fun getSelectedFontOptionFlow(): Flow<FontOption> =
        combine(
            getSelectedFontIdFlow(),
            DataStoreManager.getCustomFontPathsFlow(context)
        ) { fontId, paths ->
            val all = FontOptions.systemFonts + paths.mapIndexed { index, path ->
                val fileName = path.substringAfterLast("/").substringBeforeLast(".")
                FontOption(
                    id = "custom_$index",
                    name = fileName,
                    fontFamily = path,
                    isCustom = true,
                    fontPath = path
                )
            }
            all.find { it.id == fontId } ?: FontOption("serif", "衬线体", "serif")
        }

    suspend fun getCustomFontPaths(): List<String> = withContext(Dispatchers.IO) {
        DataStoreManager.getCustomFontPaths(context)
    }

    suspend fun addCustomFontPath(fontPath: String) = withContext(Dispatchers.IO) {
        DataStoreManager.addCustomFontPath(context, fontPath)
    }

    suspend fun removeCustomFontPath(fontPath: String) = withContext(Dispatchers.IO) {
        DataStoreManager.removeCustomFontPath(context, fontPath)
    }

    suspend fun getAllOptions(): List<FontOption> = withContext(Dispatchers.IO) {
        val customFonts = DataStoreManager.getCustomFontPaths(context).mapIndexed { index, path ->
            val fileName = path.substringAfterLast("/").substringBeforeLast(".")
            FontOption(
                id = "custom_$index",
                name = fileName,
                fontFamily = path,
                isCustom = true,
                fontPath = path
            )
        }
        FontOptions.systemFonts + customFonts
    }

    suspend fun getOptionById(id: String): FontOption? = getAllOptions().find { it.id == id }

    // ==================== 更新频率 ====================

    fun getUpdateIntervalHoursFlow(): Flow<Float> =
        DataStoreManager.getUpdateIntervalHoursFlow(context)

    suspend fun getUpdateIntervalHours(): Float = withContext(Dispatchers.IO) {
        DataStoreManager.getUpdateIntervalHours(context)
    }

    suspend fun saveUpdateIntervalHours(hours: Float) = withContext(Dispatchers.IO) {
        DataStoreManager.saveUpdateIntervalHours(context, hours)
    }

    // ==================== 历史保留条数 ====================

    fun getHistoryKeepCountFlow(): Flow<Int> = DataStoreManager.getHistoryKeepCountFlow(context)

    suspend fun getHistoryKeepCount(): Int = withContext(Dispatchers.IO) {
        DataStoreManager.getHistoryKeepCount(context)
    }

    suspend fun saveHistoryKeepCount(count: Int) = withContext(Dispatchers.IO) {
        DataStoreManager.saveHistoryKeepCount(context, count)
    }

    /** 默认保留条数 */
    val defaultHistoryKeepCount: Int get() = HistoryKeepCountOptions.DEFAULT

    // ==================== Typeface ====================

    /**
     * 构造 Typeface
     *
     * 自定义字体走文件路径；系统字体走字族名。
     */
    fun getTypeface(fontOption: FontOption?): Typeface =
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
