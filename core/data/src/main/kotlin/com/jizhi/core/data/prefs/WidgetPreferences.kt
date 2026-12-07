package com.jizhi.core.data.prefs

import com.jizhi.core.model.FontOption
import com.jizhi.core.model.LineBreakMode
import kotlinx.coroutines.flow.Flow

/**
 * 用户设置读写
 *
 * 所有设置均为**全局一份** —— 用户只有一个 App、一套偏好，
 * 多个桌面小组件实例共用同一份配置。
 *
 * ## 为什么是接口
 *
 * 这层原本是个具体类，直接持有 DataStore。后果有两个：
 *
 * 1. **单元测试无法替换它**。ViewModel 一旦依赖它，就等于依赖了
 *    真实的 DataStore —— 而 DataStore 是全局单例、跑在真实 IO 上、
 *    还持有文件锁。测试里想等一个写入落地就得靠挂钟等待，
 *    结果就是用例时好时坏（实测 4 次里有 2 次超时）。
 * 2. **依赖方向被绑死**。上层要换掉存储方案（DataStore → Proto /
 *    文件 / 内存），就得改所有 ViewModel 的构造签名。
 *
 * 抽成接口后：实现是 [DefaultWidgetPreferences]（DataStore 版），
 * 测试可以换成内存版假实现 —— 单元测试彻底不碰真实 IO。
 */
interface WidgetPreferences {

    // ==================== 快照 ====================

    /**
     * 一次性读取小组件渲染所需的全部配置
     *
     * 小组件每次刷新要读 5 项设置加 1 个缓存字段（当前诗 id），
     * 全在同一份存储里。分开读就是同一个文件读 6 遍；合成一份快照只读一遍，
     * 而且这 6 个值来自同一时刻 —— 不会渲染出「新字体 + 旧颜色」的混搭。
     */
    suspend fun getWidgetSnapshot(): WidgetSnapshot

    // ==================== 换行模式 ====================

    fun getLineBreakModeFlow(): Flow<LineBreakMode>

    suspend fun getLineBreakMode(): LineBreakMode

    suspend fun saveLineBreakMode(mode: LineBreakMode)

    // ==================== 颜色 ====================

    fun getWidgetBackgroundColorFlow(): Flow<Int>

    suspend fun getWidgetBackgroundColor(): Int

    suspend fun saveWidgetBackgroundColor(color: Int)

    fun getWidgetTextColorFlow(): Flow<Int>

    suspend fun getWidgetTextColor(): Int

    suspend fun saveWidgetTextColor(color: Int)

    // ==================== 字号 ====================

    fun getWidgetTextSizeFlow(): Flow<Int>

    suspend fun getWidgetTextSize(): Int

    suspend fun saveWidgetTextSize(size: Int)

    // ==================== 字体 ====================

    fun getSelectedFontIdFlow(): Flow<String>

    suspend fun getSelectedFontId(): String

    suspend fun saveSelectedFontId(fontId: String)

    suspend fun getSelectedFontOption(): FontOption

    /** 订阅当前选中的字体 —— 设置里换了字体，这里立即发出新值。 */
    fun getSelectedFontOptionFlow(): Flow<FontOption>

    suspend fun getCustomFontPaths(): List<String>

    suspend fun addCustomFontPath(fontPath: String)

    suspend fun removeCustomFontPath(fontPath: String)

    suspend fun getAllOptions(): List<FontOption>

    suspend fun getOptionById(id: String): FontOption?

    // ==================== 更新频率 ====================

    fun getUpdateIntervalHoursFlow(): Flow<Float>

    suspend fun getUpdateIntervalHours(): Float

    suspend fun saveUpdateIntervalHours(hours: Float)

    // ==================== 历史保留条数 ====================

    fun getHistoryKeepCountFlow(): Flow<Int>

    suspend fun getHistoryKeepCount(): Int

    suspend fun saveHistoryKeepCount(count: Int)

    /** 默认保留条数 */
    val defaultHistoryKeepCount: Int
}
