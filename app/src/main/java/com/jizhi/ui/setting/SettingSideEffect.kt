package com.jizhi.ui.setting

sealed class SettingSideEffect {
    data object NavigateBack : SettingSideEffect()
    data object RefreshWidget : SettingSideEffect()

    /**
     * 重建 Activity
     *
     * 切换语言后必须立即重建，否则设置页文案变了而其余页面仍是旧语言
     * —— MainActivity.onResume 里的 recreate() 只在切后台再回来时触发，
     * 设置页与其它页面同属一个 Activity，不会重新走 onResume。
     */
    data object RecreateActivity : SettingSideEffect()
}
