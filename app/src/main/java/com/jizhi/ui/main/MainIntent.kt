package com.jizhi.ui.main

sealed class MainIntent {
    data class LoadTodaySentence(
        val fromWidget: Boolean = false
    ) : MainIntent()

    data object ToggleFavorite : MainIntent()

    /** 换一句 —— 从本地历史中随机取一条（离线可用，不发网络请求） */
    data object Shuffle : MainIntent()

    /** 刷新 —— 重新向服务端拉取今日推荐 */
    data object Refresh : MainIntent()

    data class NavigateToDetail(val sentenceId: String) : MainIntent()
    data object NavigateToHistory : MainIntent()
    data object NavigateToSettings : MainIntent()
}
