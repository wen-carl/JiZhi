package com.jizhi.ui.about

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 版本信息展示
 *
 * App 的 `VERSION_NAME` 是 `00.00.04` 这种两位补零的形态（发版脚本生成的），
 * 直接显示给用户不直观 —— 去掉前导零更像一个正常的版本号。
 */
object VersionInfo {

    /** 版本号：去掉每段的前导零 */
    fun displayVersion(versionName: String): String =
        versionName.trim()
            .removePrefix("v")
            .split(".")
            .joinToString(".") { part ->
                part.toIntOrNull()?.toString() ?: part
            }

    /**
     * 构建日期
     *
     * `VERSION_CODE` 是构建时刻的 Unix 秒时间戳，转成日期后用户一眼能看出
     * 自己装的是哪天的构建 —— 比一个十位数字有用得多。
     */
    fun buildDate(versionCode: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(versionCode * 1000))
}
