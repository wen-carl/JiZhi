package com.jizhi.ui.navigation

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 路由构造测试
 *
 * 重点是参数转义：原先 id 直接拼进路径，id 里出现斜杠就会拼出错误的路由，
 * 而这种错误要到用户点击时才暴露。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NavRoutesTest {

    @Test
    fun `详情页路由对含斜杠与空格的 id 能安全往返`() {
        val id = "a/b c?d&e#f"
        val route = NavRoutes.detailRoute(id)

        val encoded = route.substringAfterLast('/')
        assertFalse(
            "转义后路径段里不能再出现斜杠，否则会多出一层路径：$route",
            encoded.contains('/')
        )
        assertEquals("解码后应拿回原值", id, Uri.decode(encoded))
    }

    @Test
    fun `选色页路由对含特殊字符的槽位 key 能安全往返`() {
        val slot = "primary/secondary 1"
        val route = NavRoutes.colorPickerRoute(slot)

        val encoded = route.substringAfterLast('/')
        assertFalse(
            "转义后路径段里不能再出现斜杠：$route",
            encoded.contains('/')
        )
        assertEquals("解码后应拿回原值", slot, Uri.decode(encoded))
    }

    @Test
    fun `普通 id 的路由形态保持不变`() {
        // 常规 id（UUID）不应被转义改变形态 —— 避免影响既有的深链与日志排查
        assertEquals(
            "detail/1234",
            NavRoutes.detailRoute("1234")
        )
    }
}
