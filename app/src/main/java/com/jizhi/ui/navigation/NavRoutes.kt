package com.jizhi.ui.navigation

import android.net.Uri

/**
 * 导航路由
 *
 * 路由字符串只在这里产生，且参数一律经 [Uri.encode] 转义。
 *
 * 原先的 `detailRoute(sentenceId)` 直接把 id 拼进路径
 * （`"detail/$sentenceId"`）。id 里一旦出现斜杠、空格或 `&`，
 * 拼出来的就是错误路由 —— 而这种错误要到运行时点击时才暴露。
 * 现在拼的时候转义、读的时候 [Uri.decode] 解回来，参数可以是任意字符串。
 */
object NavRoutes {

    const val MAIN = "main"
    const val HISTORY = "history"
    const val DETAIL = "detail"
    const val SETTING = "setting"

    /** 自定义主题 —— 四个槽位卡片 */
    const val CUSTOM_THEME = "custom_theme"

    /** 选色页 —— 色盘 + 取色器 + RGB 输入 */
    const val COLOR_PICKER = "color_picker"

    /** 关于页 —— 版本、简介、介绍页链接、检查更新 */
    const val ABOUT = "about"

    /**
     * 详情页路由模板
     *
     * 与 [detail] 的参数顺序必须一致 —— 两处分开放容易改一处忘一处，
     * 而模板与实参对不上时 Nav2 会在运行时抛异常。
     */
    const val DETAIL_PATTERN = "$DETAIL/{sentenceId}"

    /** 选色页路由模板，与 [colorPicker] 的参数顺序必须一致 */
    const val COLOR_PICKER_PATTERN = "$COLOR_PICKER/{slot}"

    /** 详情页路由，携带诗句 id */
    fun detailRoute(sentenceId: String) = "$DETAIL/${Uri.encode(sentenceId)}"

    /** 选色页路由，携带槽位标识 */
    fun colorPickerRoute(slot: String) = "$COLOR_PICKER/${Uri.encode(slot)}"
}
