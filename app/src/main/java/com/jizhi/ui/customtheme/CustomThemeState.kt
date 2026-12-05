package com.jizhi.ui.customtheme

import com.jizhi.core.model.ThemeSeeds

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
