package com.jizhi.ui.customtheme

import android.content.Context
import androidx.lifecycle.ViewModel
import com.jizhi.core.model.PaletteId
import com.jizhi.core.model.PresetPalettes
import com.jizhi.core.model.ThemeSeeds
import com.jizhi.ui.theme.ThemeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class CustomThemeViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(CustomThemeState())
    val state: StateFlow<CustomThemeState> = _state.asStateFlow()

    init {
        loadCurrentPalette()
    }

    fun processIntent(intent: CustomThemeIntent) {
        // 1. 纯状态迁移 —— 不碰 IO、不发副作用
        _state.update { reduce(it, intent) }

        // 2. 副作用
        when (intent) {
            is CustomThemeIntent.CurrentPaletteResolved -> Unit
            is CustomThemeIntent.StartEditing -> applyPreview(_state.value.seeds)
            is CustomThemeIntent.PreviewColor -> applyPreview(_state.value.seeds)
            is CustomThemeIntent.Cancel -> ThemeManager.endPreview()
            is CustomThemeIntent.Save -> saveToThemeManager()
            // 内部意图只改状态，没有副作用
            is CustomThemeIntent.Saved -> Unit
        }
    }

    /**
     * 纯状态归约
     *
     * 同样的 (state, intent) 永远得到同样的新状态：不读全局配置、不写磁盘、
     * 不依赖协程调度。因此状态机可以脱离协程直接单测。
     *
     * internal 是为了让单测能直接验证每一条迁移。
     */
    internal fun reduce(state: CustomThemeState, intent: CustomThemeIntent): CustomThemeState =
        when (intent) {
            // 重新载入配色：整体重置 —— 残留的编辑槽位与预览色都要丢掉
            is CustomThemeIntent.CurrentPaletteResolved -> state.copy(
                seeds = intent.seeds,
                editingSlot = null,
                previewColor = null,
                saved = false
            )
            is CustomThemeIntent.StartEditing -> state.copy(
                editingSlot = intent.slot,
                previewColor = state.seeds.colorOf(intent.slot),
                saved = false
            )
            is CustomThemeIntent.PreviewColor -> state.copy(
                seeds = state.seeds.withColor(intent.slot, intent.color),
                previewColor = intent.color
            )
            // 取消：回滚到已持久化的种子色。注意 saved 不受影响 ——
            // 它记录的是「有没有保存过」，不是「当前是不是预览态」
            is CustomThemeIntent.Cancel -> state.copy(
                seeds = intent.persistedSeeds,
                editingSlot = null,
                previewColor = null
            )
            // 保存：状态要等主题管理器写完才翻转，由内部意图带回
            is CustomThemeIntent.Save -> state
            is CustomThemeIntent.Saved -> state.copy(
                editingSlot = null,
                previewColor = null,
                saved = true
            )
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
        processIntent(CustomThemeIntent.CurrentPaletteResolved(seeds))
    }

    /**
     * 开始编辑某个槽位 —— 实时预览，不落盘
     */
    fun startEditing(slot: ThemeSlot) {
        processIntent(CustomThemeIntent.StartEditing(slot))
    }

    /**
     * 预览某个颜色 —— 立即生效，不落盘
     */
    fun previewColor(slot: ThemeSlot, color: Int) {
        processIntent(CustomThemeIntent.PreviewColor(slot, color))
    }

    /**
     * 结束预览但未保存 —— 回滚到已持久化的值
     */
    fun cancel() {
        processIntent(CustomThemeIntent.Cancel(ThemeManager.persisted.customSeeds))
    }

    /**
     * 保存
     */
    fun save() {
        processIntent(CustomThemeIntent.Save)
    }

    private fun saveToThemeManager() {
        val config = ThemeManager.current.copy(
            palette = PaletteId.CUSTOM,
            customSeeds = _state.value.seeds
        )
        ThemeManager.persist(context, config)
        // 落盘完成之后才把「已保存」反映到状态上
        processIntent(CustomThemeIntent.Saved)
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
