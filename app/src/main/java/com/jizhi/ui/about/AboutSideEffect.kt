package com.jizhi.ui.about

/**
 * 关于页副作用
 */
sealed interface AboutSideEffect {

    /** 打开外部链接 */
    data class OpenUrl(val url: String) : AboutSideEffect
}
