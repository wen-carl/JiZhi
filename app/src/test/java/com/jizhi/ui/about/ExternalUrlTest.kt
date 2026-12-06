package com.jizhi.ui.about

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 外部链接白名单
 *
 * 链接最终会交给系统的 Intent 派发，或在网页上写进 href ——
 * 白名单一旦漏了 scheme 或主机，等于把唤起任意组件的权力交出去。
 */
class ExternalUrlTest {

    @Test
    fun `GitHub 仓库与下载直链放行`() {
        assertTrue(ExternalUrl.isAllowed("https://github.com/wen-carl/JiZhi"))
        assertTrue(ExternalUrl.isAllowed("https://github.com/wen-carl/JiZhi/releases/latest"))
        assertTrue(
            ExternalUrl.isAllowed(
                "https://github.com/wen-carl/JiZhi/releases/download/v1.0.0/JiZhi.apk"
            )
        )
        assertTrue(
            ExternalUrl.isAllowed(
                "https://release-assets.githubusercontent.com/o/123/JiZhi.apk"
            )
        )
    }

    @Test
    fun `自定义 scheme 一律拒绝`() {
        assertFalse(ExternalUrl.isAllowed("intent://evil#Intent;scheme=zxing;end"))
        assertFalse(ExternalUrl.isAllowed("javascript:alert(1)"))
        assertFalse(ExternalUrl.isAllowed("file:///sdcard/Download/JiZhi.apk"))
        assertFalse(ExternalUrl.isAllowed("http://github.com/wen-carl/JiZhi"))
    }

    @Test
    fun `主机不是 GitHub 的地址拒绝`() {
        assertFalse(ExternalUrl.isAllowed("https://example.com/JiZhi.apk"))
        // 主机名里带着 github.com 但真正的主机是别的
        assertFalse(ExternalUrl.isAllowed("https://github.com.evil.com/JiZhi.apk"))
        // 真主机藏在 userinfo 里
        assertFalse(ExternalUrl.isAllowed("https://github.com@evil.com/JiZhi.apk"))
    }

    @Test
    fun `空串与残缺链接拒绝`() {
        assertFalse(ExternalUrl.isAllowed(""))
        assertFalse(ExternalUrl.isAllowed("not a url"))
        assertFalse(ExternalUrl.isAllowed("https://"))
    }

    @Test
    fun `不合法时退回备用链接`() {
        assertTrue(
            ExternalUrl.sanitize("https://example.com/x.apk", "https://github.com/fallback") ==
                "https://github.com/fallback"
        )
        assertTrue(
            ExternalUrl.sanitize("https://github.com/x.apk", "https://github.com/fallback") ==
                "https://github.com/x.apk"
        )
    }
}
