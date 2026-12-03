package com.jizhi.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * 从 Context 逐层解包出 Activity
 *
 * Compose 的 LocalContext 在 Activity 内即 Activity，
 * 但在 Dialog / Popup 等场景下可能是 ContextWrapper，
 * 因此逐层向上查找。
 */
fun Context.findActivity(): Activity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
