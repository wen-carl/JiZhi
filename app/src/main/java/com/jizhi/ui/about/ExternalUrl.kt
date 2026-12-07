package com.jizhi.ui.about

import com.jizhi.core.data.DataConstants
import java.net.URI

/**
 * 外部链接的白名单
 *
 * 下载链接来自 GitHub Releases 的接口响应。响应里给什么我们就打开什么，
 * 等于把「能不能唤起任意 App」的决定权交给了远端：
 * 一个被篡改的响应就能让「下载」按钮唤起任意组件（`intent://`），
 * 放到网页上还会变成一段可点的脚本（`javascript:`）。
 *
 * 因此只放行 https，且主机必须是 GitHub 自家的域名 ——
 * 接口正常返回的直链要么在 github.com，要么在 githubusercontent.com。
 */
object ExternalUrl {

    /** 允许的主机名（全部小写） */
    private val ALLOWED_HOSTS = setOf(
        "github.com",
        "www.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    /** GitHub 的下载直链在 githubusercontent.com 的各个子域下 */
    private const val ALLOWED_HOST_SUFFIX = ".githubusercontent.com"

    /** 自己的 Pages 站点 —— 从常量里取，免得两处各写一份域名 */
    private val PROJECT_PAGES_HOST: String? =
        runCatching { URI(DataConstants.GITHUB_PAGES_URL).host }.getOrNull()

    /**
     * 这个链接允许被打开吗
     *
     * 用 [URI] 而不是字符串前缀判断 —— `https://github.com@evil.com/` 这种
     * 把真主机藏在 userinfo 里的写法，靠前缀是拦不住的。
     */
    fun isAllowed(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host in ALLOWED_HOSTS ||
            host.endsWith(ALLOWED_HOST_SUFFIX) ||
            host == PROJECT_PAGES_HOST
    }

    /**
     * 允许就用它，不允许退回 [fallback]
     *
     * 宁可给用户一个能用的 Releases 页，也不给一个来路不明的链接。
     */
    fun sanitize(url: String, fallback: String): String = if (isAllowed(url)) url else fallback
}
