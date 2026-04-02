package com.jizhi.ui.navigation

object NavRoutes {
    const val MAIN = "main"
    const val HISTORY = "history"
    const val DETAIL = "detail"
    const val SETTING = "setting"

    fun detailRoute(sentenceId: String) = "$DETAIL/$sentenceId"
}