package com.jizhi.ui.about

/**
 * 关于页意图
 *
 * 分两类：
 *
 * - **用户意图**：由界面派发 —— 检查更新、打开链接。
 * - **内部意图**：副作用的结果回灌 —— 检查完了，结果是什么。
 *
 * 内部意图的存在是为了让**全部状态迁移落在一个纯函数里**
 * （见 [AboutViewModel.reduce]）：网络结果不直接改状态，
 * 而是作为新的意图重新进来。状态机因此不依赖协程与 IO，可以直接单测。
 */
sealed interface AboutIntent {

    /** 载入版本信息 */
    data object Load : AboutIntent

    /** 检查更新 */
    data object CheckUpdate : AboutIntent

    /** 打开一个外部链接 */
    data class OpenUrl(val url: String) : AboutIntent

    /** 检查结束，结果回灌 */
    data class UpdateChecked(val state: UpdateState) : AboutIntent

    /** 版本信息回灌 —— 由本机构建信息算出，不涉及网络 */
    data class VersionLoaded(val versionName: String, val buildDate: String) : AboutIntent
}
