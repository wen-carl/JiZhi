package com.jizhi.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jizhi.core.model.FontId
import com.jizhi.core.model.HistoryKeepCountOptions
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.core.model.UpdateIntervalOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(name = "jizhi_token_prefs")
private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "jizhi_widget_prefs")

object DataStoreManager {

    private val KEY_USER_TOKEN = stringPreferencesKey("user_token")

    suspend fun getToken(context: Context): String {
        return context.tokenDataStore.data.first()[KEY_USER_TOKEN] ?: ""
    }

    suspend fun saveToken(context: Context, token: String) {
        context.tokenDataStore.edit { preferences ->
            preferences[KEY_USER_TOKEN] = token
        }
    }

    suspend fun clearToken(context: Context) {
        context.tokenDataStore.edit { preferences ->
            preferences.remove(KEY_USER_TOKEN)
        }
    }

    /**
     * 「当前诗」的 id
     *
     * 只存 id —— 诗的正文与收藏状态一律以 Room 为准，
     * 这里存的只是「当前指向哪一条」的指针。
     */
    private val KEY_WIDGET_ID = stringPreferencesKey("widget_id")
    private val KEY_WIDGET_UPDATE_TIME = longPreferencesKey("widget_update_time")

    // 小组件配置相关的 Keys
    private val KEY_LINE_BREAK_MODE = intPreferencesKey("line_break_mode")
    private val KEY_WIDGET_BACKGROUND_COLOR = longPreferencesKey("widget_background_color")
    private val KEY_WIDGET_TEXT_COLOR = longPreferencesKey("widget_text_color")
    private val KEY_WIDGET_TEXT_SIZE = intPreferencesKey("widget_text_size")
    private val KEY_SELECTED_FONT_ID = stringPreferencesKey("selected_font_id")
    private val KEY_CUSTOM_FONT_PATHS = stringPreferencesKey("custom_font_paths")
    private val KEY_UPDATE_INTERVAL_HOURS = stringPreferencesKey("update_interval_hours")
    private val KEY_HISTORY_KEEP_COUNT = intPreferencesKey("history_keep_count")

    /**
     * 记录「当前诗」的 id
     *
     * 只存 id —— 诗的正文与收藏状态一律以 Room 为准，
     * 这里存的只是「当前指向哪一条」的指针。
     */
    suspend fun saveCurrentSentenceId(context: Context, id: String) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_WIDGET_ID] = id
            preferences[KEY_WIDGET_UPDATE_TIME] = System.currentTimeMillis()
        }
    }

    /**
     * 读取「当前诗」的 id
     *
     * 空串表示还没有当前诗 —— 首次安装、用户清过历史都可能是这个状态。
     */
    suspend fun getCurrentSentenceId(context: Context): String {
        return context.widgetDataStore.data.first()[KEY_WIDGET_ID] ?: ""
    }

    /**
     * 一次性读取小组件渲染所需的全部配置
     *
     * 这 6 个键都在同一个 DataStore 文件里，一次收集全部取出，
     * 免得小组件每次刷新都把同一个文件读多遍。
     */
    suspend fun getWidgetSnapshot(context: Context): WidgetSnapshot {
        val preferences = context.widgetDataStore.data.first()
        val textColor = preferences[KEY_WIDGET_TEXT_COLOR] ?: DEFAULT_WIDGET_TEXT_COLOR
        val backgroundColor = preferences[KEY_WIDGET_BACKGROUND_COLOR]
            ?: DEFAULT_WIDGET_BACKGROUND_COLOR
        return WidgetSnapshot(
            textColor = textColor.toInt(),
            backgroundColor = backgroundColor.toInt(),
            lineBreakMode = LineBreakMode.fromValue(preferences[KEY_LINE_BREAK_MODE] ?: 0),
            textSize = preferences[KEY_WIDGET_TEXT_SIZE] ?: DEFAULT_WIDGET_TEXT_SIZE,
            fontId = preferences[KEY_SELECTED_FONT_ID] ?: DEFAULT_SELECTED_FONT_ID,
            currentSentenceId = preferences[KEY_WIDGET_ID] ?: ""
        )
    }

    // ==================== 小组件配置存储 ====================

    // LineBreakMode Flow
    fun getLineBreakModeFlow(context: Context): Flow<Int> {
        return context.widgetDataStore.data.map { preferences ->
            preferences[KEY_LINE_BREAK_MODE] ?: 0
        }
    }

    suspend fun getLineBreakMode(context: Context): Int {
        return getLineBreakModeFlow(context).first()
    }

    suspend fun saveLineBreakMode(context: Context, mode: Int) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_LINE_BREAK_MODE] = mode
        }
    }

    // WidgetBackgroundColor Flow
    fun getWidgetBackgroundColorFlow(context: Context): Flow<Long> {
        return context.widgetDataStore.data.map { preferences ->
            preferences[KEY_WIDGET_BACKGROUND_COLOR] ?: DEFAULT_WIDGET_BACKGROUND_COLOR
        }
    }

    suspend fun getWidgetBackgroundColor(context: Context): Long {
        return getWidgetBackgroundColorFlow(context).first()
    }

    suspend fun saveWidgetBackgroundColor(context: Context, color: Long) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_WIDGET_BACKGROUND_COLOR] = color
        }
    }

    // WidgetTextColor Flow
    fun getWidgetTextColorFlow(context: Context): Flow<Long> {
        return context.widgetDataStore.data.map { preferences ->
            preferences[KEY_WIDGET_TEXT_COLOR] ?: DEFAULT_WIDGET_TEXT_COLOR
        }
    }

    suspend fun getWidgetTextColor(context: Context): Long {
        return getWidgetTextColorFlow(context).first()
    }

    suspend fun saveWidgetTextColor(context: Context, color: Long) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_WIDGET_TEXT_COLOR] = color
        }
    }

    // SelectedFontId Flow
    fun getSelectedFontIdFlow(context: Context): Flow<String> {
        return context.widgetDataStore.data.map { preferences ->
            preferences[KEY_SELECTED_FONT_ID] ?: DEFAULT_SELECTED_FONT_ID
        }
    }

    suspend fun getSelectedFontId(context: Context): String {
        return getSelectedFontIdFlow(context).first()
    }

    suspend fun saveSelectedFontId(context: Context, fontId: String) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_SELECTED_FONT_ID] = fontId
        }
    }

    // CustomFontPaths Flow
    fun getCustomFontPathsFlow(context: Context): Flow<List<String>> {
        return context.widgetDataStore.data.map { preferences ->
            val json = preferences[KEY_CUSTOM_FONT_PATHS] ?: "[]"
            try {
                org.json.JSONArray(json).let { arr ->
                    (0 until arr.length()).map { arr.getString(it) }
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun getCustomFontPaths(context: Context): List<String> {
        return getCustomFontPathsFlow(context).first()
    }

    suspend fun saveCustomFontPaths(context: Context, paths: List<String>) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_CUSTOM_FONT_PATHS] = org.json.JSONArray(paths).toString()
        }
    }

    suspend fun addCustomFontPath(context: Context, fontPath: String) {
        val currentPaths = getCustomFontPaths(context).toMutableList()
        if (!currentPaths.contains(fontPath)) {
            currentPaths.add(fontPath)
            saveCustomFontPaths(context, currentPaths)
        }
    }

    suspend fun removeCustomFontPath(context: Context, fontPath: String) {
        val currentPaths = getCustomFontPaths(context).toMutableList()
        currentPaths.remove(fontPath)
        saveCustomFontPaths(context, currentPaths)
    }

    // UpdateIntervalHours Flow
    fun getUpdateIntervalHoursFlow(context: Context): Flow<Float> {
        return context.widgetDataStore.data.map { preferences ->
            preferences[KEY_UPDATE_INTERVAL_HOURS]?.toFloatOrNull()
                ?: UpdateIntervalOptions.DEFAULT_HOURS
        }
    }

    suspend fun getUpdateIntervalHours(context: Context): Float {
        return getUpdateIntervalHoursFlow(context).first()
    }

    suspend fun saveUpdateIntervalHours(context: Context, hours: Float) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_UPDATE_INTERVAL_HOURS] = hours.toString()
        }
    }

    // ==================== 小组件字号 ====================

    fun getWidgetTextSizeFlow(context: Context): Flow<Int> {
        return context.widgetDataStore.data.map { preferences ->
            preferences[KEY_WIDGET_TEXT_SIZE] ?: DEFAULT_WIDGET_TEXT_SIZE
        }
    }

    suspend fun getWidgetTextSize(context: Context): Int {
        return getWidgetTextSizeFlow(context).first()
    }

    suspend fun saveWidgetTextSize(context: Context, size: Int) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_WIDGET_TEXT_SIZE] = size
        }
    }

    // ==================== 主题 ====================

    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_THEME_PALETTE = stringPreferencesKey("theme_palette")
    private val KEY_THEME_CUSTOM_SEEDS = stringPreferencesKey("theme_custom_seeds")

    fun getThemeModeFlow(context: Context): Flow<String> =
        context.widgetDataStore.data.map { it[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.value }

    suspend fun getThemeMode(context: Context): String = getThemeModeFlow(context).first()

    suspend fun saveThemeMode(context: Context, mode: String) {
        context.widgetDataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    fun getThemePaletteFlow(context: Context): Flow<String> =
        context.widgetDataStore.data.map { it[KEY_THEME_PALETTE] ?: PaletteId.WALLPAPER.value }

    suspend fun getThemePalette(context: Context): String = getThemePaletteFlow(context).first()

    suspend fun saveThemePalette(context: Context, palette: String) {
        context.widgetDataStore.edit { it[KEY_THEME_PALETTE] = palette }
    }

    fun getThemeCustomSeedsFlow(context: Context): Flow<String> =
        context.widgetDataStore.data.map { it[KEY_THEME_CUSTOM_SEEDS] ?: "" }

    suspend fun getThemeCustomSeeds(context: Context): String =
        getThemeCustomSeedsFlow(context).first()

    suspend fun saveThemeCustomSeeds(context: Context, seeds: String) {
        context.widgetDataStore.edit { it[KEY_THEME_CUSTOM_SEEDS] = seeds }
    }

    // ==================== 历史记录保留条数 ====================

    fun getHistoryKeepCountFlow(context: Context): Flow<Int> {
        return context.widgetDataStore.data.map { preferences ->
            preferences[KEY_HISTORY_KEEP_COUNT] ?: DEFAULT_HISTORY_KEEP_COUNT
        }
    }

    suspend fun getHistoryKeepCount(context: Context): Int {
        return getHistoryKeepCountFlow(context).first()
    }

    suspend fun saveHistoryKeepCount(context: Context, count: Int) {
        context.widgetDataStore.edit { preferences ->
            preferences[KEY_HISTORY_KEEP_COUNT] = count
        }
    }
}

/** 小组件默认字号 */
const val DEFAULT_WIDGET_TEXT_SIZE = 16

/** 默认保留的历史记录条数 */
const val DEFAULT_HISTORY_KEEP_COUNT = HistoryKeepCountOptions.DEFAULT

/**
 * 小组件默认文字色（白）
 *
 * 存的是 ARGB 的**无符号** 32 位值 —— 这里的 key 是 longPreferencesKey，
 * 直接写 `WidgetColors.WHITE`（Int，值为 -1）会存成 -1L，
 * 与历史写入的 4294967295 对不上，颜色会被读成黑色。
 * 所以这里必须保持 Long 字面量，不要改成 WidgetColors.WHITE。
 */
const val DEFAULT_WIDGET_TEXT_COLOR = 0xFFFFFFFFL

/** 小组件默认背景色（透明） */
const val DEFAULT_WIDGET_BACKGROUND_COLOR = 0L

/** 默认选中的字体 id */
const val DEFAULT_SELECTED_FONT_ID = FontId.DEFAULT_SELECTED
