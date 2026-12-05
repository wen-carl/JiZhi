package com.jizhi.ui.customtheme

import com.jizhi.core.model.ThemeSeeds

/**
 * 自定义主题的意图
 *
 * 分两类：
 *
 * - **用户意图**：由界面派发 —— 开始编辑、预览颜色、取消、保存。
 * - **内部意图**：副作用的结果回灌 —— 当前生效的配色已解析、保存已完成。
 *
 * 内部意图的存在是为了让**全部状态迁移落在一个纯函数里**
 * （见 [CustomThemeViewModel.reduce]）：读取全局配色、写入主题管理器等
 * 动作不再直接改状态，而是把结果作为新的意图重新进来。这样状态机不依赖
 * 全局单例与磁盘，可以直接单测。
 *
 * 注意：自定义主题页与选色页历史上直接调用 ViewModel 的方法
 * （`previewColor` / `cancel` / `save`），因此这些方法保留为公开入口，
 * 它们内部转成对应的意图再交给 [CustomThemeViewModel.processIntent]。
 */
sealed interface CustomThemeIntent {

    /** 当前生效的配色已解析出来 —— 作为编辑的起点 */
    data class CurrentPaletteResolved(val seeds: ThemeSeeds) : CustomThemeIntent

    /** 开始编辑某个槽位 —— 实时预览，不落盘 */
    data class StartEditing(val slot: ThemeSlot) : CustomThemeIntent

    /** 预览某个颜色 —— 立即生效，不落盘 */
    data class PreviewColor(val slot: ThemeSlot, val color: Int) : CustomThemeIntent

    /** 结束预览但未保存 —— 回滚到已持久化的值 */
    data class Cancel(val persistedSeeds: ThemeSeeds) : CustomThemeIntent

    /** 保存 */
    data object Save : CustomThemeIntent

    // ---------- 内部意图：副作用结果回灌 ----------

    /** 已写入主题管理器 —— 保存完成 */
    data object Saved : CustomThemeIntent
}
