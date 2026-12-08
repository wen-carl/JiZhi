package com.jizhi.testing

import com.jizhi.core.data.prefs.DEFAULT_WIDGET_TEXT_SIZE
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.core.data.prefs.WidgetSnapshot
import com.jizhi.core.model.FontId
import com.jizhi.core.model.FontOption
import com.jizhi.core.model.FontOptions
import com.jizhi.core.model.HistoryKeepCountOptions
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.UpdateIntervalOptions
import com.jizhi.core.model.WidgetColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * 内存版偏好假实现
 *
 * 真实实现 [com.jizhi.core.data.prefs.DefaultWidgetPreferences] 走 DataStore：
 * 全局单例、真实 IO、还持有文件锁。单元测试一旦碰到它，就得靠挂钟等待写入落地，
 * 结果是用例时好时坏（实测 4 次里有 2 次超时）。
 *
 * 这里全部用 StateFlow 模拟 —— 没有 IO、没有锁、没有时序等待，
 * 用例的推进完全由测试调度器决定。
 */
class FakeWidgetPreferences : WidgetPreferences {

    private val lineBreakMode = MutableStateFlow(LineBreakMode.DEFAULT)
    private val backgroundColor = MutableStateFlow(WidgetColors.TRANSPARENT)
    private val textColor = MutableStateFlow(WidgetColors.WHITE)
    private val textSize = MutableStateFlow(DEFAULT_WIDGET_TEXT_SIZE)
    private val selectedFontId = MutableStateFlow(FontId.SERIF)
    private val customFontPaths = MutableStateFlow<List<String>>(emptyList())
    private val updateIntervalHours = MutableStateFlow(UpdateIntervalOptions.DEFAULT_HOURS)
    private val historyKeepCount = MutableStateFlow(HistoryKeepCountOptions.DEFAULT)

    // ==================== 快照 ====================

    override suspend fun getWidgetSnapshot(): WidgetSnapshot = WidgetSnapshot(
        textColor = textColor.value,
        backgroundColor = backgroundColor.value,
        lineBreakMode = lineBreakMode.value,
        textSize = textSize.value,
        fontId = selectedFontId.value,
        currentSentenceId = ""
    )

    // ==================== 换行模式 ====================

    override fun getLineBreakModeFlow(): Flow<LineBreakMode> = lineBreakMode

    override suspend fun getLineBreakMode(): LineBreakMode = lineBreakMode.value

    override suspend fun saveLineBreakMode(mode: LineBreakMode) {
        lineBreakMode.value = mode
    }

    // ==================== 颜色 ====================

    override fun getWidgetBackgroundColorFlow(): Flow<Int> = backgroundColor

    override suspend fun getWidgetBackgroundColor(): Int = backgroundColor.value

    override suspend fun saveWidgetBackgroundColor(color: Int) {
        backgroundColor.value = color
    }

    override fun getWidgetTextColorFlow(): Flow<Int> = textColor

    override suspend fun getWidgetTextColor(): Int = textColor.value

    override suspend fun saveWidgetTextColor(color: Int) {
        textColor.value = color
    }

    // ==================== 字号 ====================

    override fun getWidgetTextSizeFlow(): Flow<Int> = textSize

    override suspend fun getWidgetTextSize(): Int = textSize.value

    override suspend fun saveWidgetTextSize(size: Int) {
        textSize.value = size
    }

    // ==================== 字体 ====================

    override fun getSelectedFontIdFlow(): Flow<String> = selectedFontId

    override suspend fun getSelectedFontId(): String = selectedFontId.value

    override suspend fun saveSelectedFontId(fontId: String) {
        selectedFontId.value = fontId
    }

    override suspend fun getSelectedFontOption(): FontOption =
        getOptionById(selectedFontId.value) ?: FontOptions.default

    override fun getSelectedFontOptionFlow(): Flow<FontOption> =
        selectedFontId.map { id ->
            getAllOptionsSync().find { it.id == id } ?: FontOptions.default
        }

    override suspend fun getCustomFontPaths(): List<String> = customFontPaths.value

    override suspend fun addCustomFontPath(fontPath: String) {
        customFontPaths.value = customFontPaths.value + fontPath
    }

    override suspend fun removeCustomFontPath(fontPath: String) {
        customFontPaths.value = customFontPaths.value - fontPath
    }

    override suspend fun getAllOptions(): List<FontOption> = getAllOptionsSync()

    override suspend fun getOptionById(id: String): FontOption? =
        getAllOptionsSync().find { it.id == id }

    private fun getAllOptionsSync(): List<FontOption> {
        val custom = customFontPaths.value.mapIndexed { index, path ->
            FontOption(
                id = FontId.custom(index),
                fontFamily = path,
                fontPath = path
            )
        }
        return FontOptions.systemFonts + custom
    }

    // ==================== 更新频率 ====================

    override fun getUpdateIntervalHoursFlow(): Flow<Float> = updateIntervalHours

    override suspend fun getUpdateIntervalHours(): Float = updateIntervalHours.value

    override suspend fun saveUpdateIntervalHours(hours: Float) {
        updateIntervalHours.value = hours
    }

    // ==================== 历史保留条数 ====================

    override fun getHistoryKeepCountFlow(): Flow<Int> = historyKeepCount

    override suspend fun getHistoryKeepCount(): Int = historyKeepCount.value

    override suspend fun saveHistoryKeepCount(count: Int) {
        historyKeepCount.value = count
    }

    override val defaultHistoryKeepCount: Int get() = HistoryKeepCountOptions.DEFAULT
}
