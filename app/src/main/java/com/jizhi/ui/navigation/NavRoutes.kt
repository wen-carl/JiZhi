package com.jizhi.ui.navigation

object NavRoutes {
    const val MAIN = "main"
    const val HISTORY = "history"
    const val DETAIL = "detail"
    const val SETTING = "setting"

    /** 自定义主题 —— 四个槽位卡片 */
    const val CUSTOM_THEME = "custom_theme"

    /** 选色页 —— 色盘 + 取色器 + RGB 输入 */
    const val COLOR_PICKER = "color_picker"

    fun detailRoute(sentenceId: String) = "$DETAIL/$sentenceId"

    /** 选色页路由，携带槽位标识 */
    fun colorPickerRoute(slot: String) = "$COLOR_PICKER/$slot"
}
