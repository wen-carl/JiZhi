package com.jizhi.core.data

/**
 * 数据层常量
 */
object DataConstants {

    /**
     * 今日诗词 API 基础地址
     */
    const val API_BASE_URL = "https://v2.jinrishici.com/"

    /**
     * 项目仓库地址
     */
    const val GITHUB_REPO_URL = "https://github.com/wen-carl/JiZhi"

    /**
     * GitHub API 基础地址 —— 检查更新用
     */
    const val GITHUB_RELEASE_API_URL = "https://api.github.com/"

    /**
     * 面向普通用户的中文介绍站
     */
    const val GITHUB_PAGES_URL = "https://wen-carl.github.io/JiZhi/"

    /**
     * 许可证全文
     */
    const val GITHUB_LICENSE_URL = "https://github.com/wen-carl/JiZhi/blob/main/LICENSE"

    /**
     * Release 页面 —— 检查更新拿不到 APK 直链时的兜底
     */
    const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases/latest"
}
