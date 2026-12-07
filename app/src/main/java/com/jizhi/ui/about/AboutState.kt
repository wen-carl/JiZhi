package com.jizhi.ui.about

/**
 * 检查更新的状态
 */
sealed interface UpdateState {

    /** 还没检查过 */
    data object Idle : UpdateState

    /** 正在检查 */
    data object Checking : UpdateState

    /** 已是最新版本 */
    data class Latest(val version: String) : UpdateState

    /** 有新版本，[downloadUrl] 指向 APK 直链或 Release 页 */
    data class Available(val version: String, val downloadUrl: String) : UpdateState

    /** 检查失败 —— 无网、被限流都可能 */
    data class Failed(val message: String) : UpdateState
}

data class AboutState(
    /** 归一化后的版本号，如 "0.0.4" */
    val versionName: String = "",
    /** 构建日期，如 "2025-12-05" */
    val buildDate: String = "",
    val updateState: UpdateState = UpdateState.Idle
) {
    companion object {
        fun initial() = AboutState()
    }
}
