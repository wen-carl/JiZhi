package com.jizhi.ui.customtheme

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.PresetPalettes
import com.jizhi.core.model.ThemeSeeds
import com.jizhi.ui.theme.ThemeConfig
import com.jizhi.ui.theme.ThemeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 自定义主题的状态
 */
data class CustomThemeState(
    val seeds: ThemeSeeds = ThemeSeeds.DEFAULT,
    /** 正在编辑的槽位（选色页用） */
    val editingSlot: ThemeSlot? = null,
    /** 实时预览中的颜色 */
    val previewColor: Int? = null,
    /** 是否已保存 */
    val saved: Boolean = false
)

@HiltViewModel
class CustomThemeViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(CustomThemeState())
    val state: StateFlow<CustomThemeState> = _state.asStateFlow()

    init {
        loadCurrentPalette()
    }

    /**
     * 载入当前生效的配色作为编辑起点
     *
     * - 自定义主题 → 用户的四个种子色
     * - 预设主题 → 该预设的种子色
     * - 跟随壁纸 → 无法反推种子色，用默认的青花瓷
     *
     * 每次进入自定义页都重新载入 —— 否则用户从设置页「以当前配色为基础自定义」
     * 时带进来的会是上一次的残留值。
     */
    fun loadCurrentPalette() {
        val current = ThemeManager.current
        val seeds = when {
            current.palette == PaletteId.CUSTOM -> current.customSeeds
            else -> PresetPalettes.seedsOf(current.palette) ?: ThemeSeeds.DEFAULT
        }
        _state.value = CustomThemeState(seeds = seeds)
    }

    /**
     * 开始编辑某个槽位 —— 实时预览，不落盘
     */
    fun startEditing(slot: ThemeSlot) {
        _state.update {
            it.copy(editingSlot = slot, previewColor = it.seeds.colorOf(slot), saved = false)
        }
        applyPreview(_state.value.seeds)
    }

    /**
     * 预览某个颜色 —— 立即生效，不落盘
     */
    fun previewColor(slot: ThemeSlot, color: Int) {
        val seeds = _state.value.seeds.withColor(slot, color)
        _state.update { it.copy(seeds = seeds, previewColor = color) }
        applyPreview(seeds)
    }

    /**
     * 结束预览但未保存 —— 回滚到已持久化的值
     */
    fun cancel() {
        val persisted = ThemeManager.persisted
        _state.update {
            it.copy(
                seeds = persisted.customSeeds,
                editingSlot = null,
                previewColor = null
            )
        }
        ThemeManager.endPreview()
    }

    /**
     * 保存
     */
    fun save() {
        val config = ThemeManager.current.copy(
            palette = PaletteId.CUSTOM,
            customSeeds = _state.value.seeds
        )
        ThemeManager.persist(context, config)
        _state.update { it.copy(editingSlot = null, previewColor = null, saved = true) }
    }

    private fun applyPreview(seeds: ThemeSeeds) {
        ThemeManager.preview(
            ThemeManager.current.copy(
                palette = PaletteId.CUSTOM,
                customSeeds = seeds
            )
        )
    }

    override fun onCleared() {
        super.onCleared()
        // 离开页面仍未保存则回滚到已持久化的配置
        if (!_state.value.saved) {
            ThemeManager.endPreview()
        }
    }
}
