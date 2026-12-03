package com.jizhi.ui.theme

import android.content.Context
import com.jizhi.core.data.prefs.DataStoreManager
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.ThemeMode
import com.jizhi.core.model.ThemeSeeds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 主题状态中心
 *
 * 持有当前生效的主题配置，全局唯一。
 *
 * - **持久化配置**来自 DataStore
 * - **预览配置**只在内存中（选色过程中），离开页面时回滚
 *
 * 预览与持久化配置都写进 [config] 这个 StateFlow —— Compose 只订阅它，
 * 因此预览时全 App 会即时重绘。
 */
object ThemeManager {

    private val scope = CoroutineScope(SupervisorJob())

    private val _config = MutableStateFlow(ThemeConfig.DEFAULT)
    val config: StateFlow<ThemeConfig> = _config.asStateFlow()

    /** 已持久化的配置（不受预览影响） */
    private var persistedConfig: ThemeConfig = ThemeConfig.DEFAULT

    /** 当前生效的配置 */
    val current: ThemeConfig get() = _config.value

    /** 已持久化的配置 */
    val persisted: ThemeConfig get() = persistedConfig

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * 从持久化存储加载
     */
    fun load(context: Context) {
        scope.launch {
            val mode = ThemeMode.fromValue(DataStoreManager.getThemeMode(context))
            val palette = PaletteId.fromValue(DataStoreManager.getThemePalette(context))
            val seeds = parseSeeds(DataStoreManager.getThemeCustomSeeds(context))
            val config = ThemeConfig(mode, palette, seeds)
            persistedConfig = config
            _config.value = config
        }
    }

    /**
     * 持久化并立即生效
     */
    fun persist(context: Context, config: ThemeConfig) {
        persistedConfig = config
        _config.value = config
        scope.launch {
            DataStoreManager.saveThemeMode(context, config.mode.value)
            DataStoreManager.saveThemePalette(context, config.palette.value)
            DataStoreManager.saveThemeCustomSeeds(context, serializeSeeds(config.customSeeds))
        }
    }

    /**
     * 设置预览配置（不落盘）
     *
     * 写入 [config] 使 Compose 立即重绘。
     */
    fun preview(config: ThemeConfig) {
        _config.value = config
    }

    /**
     * 结束预览 —— 回滚到已持久化的值
     */
    fun endPreview() {
        _config.value = persistedConfig
    }

    /**
     * 序列化种子色
     */
    fun serializeSeeds(seeds: ThemeSeeds): String =
        json.encodeToString(SeedsDto.serializer(), SeedsDto.of(seeds))

    /**
     * 解析种子色；失败时回退到默认
     */
    fun parseSeeds(raw: String): ThemeSeeds {
        if (raw.isEmpty()) return ThemeSeeds.DEFAULT
        return runCatching {
            SeedsDto.from(json.decodeFromString(SeedsDto.serializer(), raw))
        }.getOrDefault(ThemeSeeds.DEFAULT)
    }

    @Serializable
    private data class SeedsDto(
        val primary: Int = 0,
        val secondary: Int = 0,
        val tertiary: Int = 0,
        val background: Int = 0
    ) {
        companion object {
            fun of(seeds: ThemeSeeds) = SeedsDto(
                seeds.primary, seeds.secondary, seeds.tertiary, seeds.background
            )

            fun from(dto: SeedsDto) = ThemeSeeds(
                dto.primary, dto.secondary, dto.tertiary, dto.background
            )
        }
    }
}
