package com.jizhi.ui.setting

sealed class SettingSideEffect {
    data object NavigateBack : SettingSideEffect()
    data object RefreshWidget : SettingSideEffect()
}
