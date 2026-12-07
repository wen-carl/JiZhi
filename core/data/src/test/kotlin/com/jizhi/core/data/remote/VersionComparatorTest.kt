package com.jizhi.core.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun `相同版本不算新版本`() {
        assertFalse(VersionComparator.isNewer("00.00.04", "00.00.04"))
    }

    @Test
    fun `更大的次版本号算新版本`() {
        assertTrue(VersionComparator.isNewer("00.00.05", "00.00.04"))
    }

    @Test
    fun `跨过十位后仍按数值比较`() {
        // 字符串比较会把 "00.00.10" 判成比 "00.00.09" 小 —— 这条用例就是防这个
        assertTrue(VersionComparator.isNewer("00.00.10", "00.00.09"))
        assertFalse(VersionComparator.isNewer("00.00.09", "00.00.10"))
    }

    @Test
    fun `带 v 前缀的 tag 与不带前缀等价`() {
        assertFalse(VersionComparator.isNewer("v1.2.3", "1.2.3"))
        assertTrue(VersionComparator.isNewer("v1.2.4", "1.2.3"))
    }

    @Test
    fun `无法解析的版本号一律视为没有新版本`() {
        assertFalse(VersionComparator.isNewer("nightly", "00.00.04"))
        assertFalse(VersionComparator.isNewer("00.00.05", "nightly"))
        assertFalse(VersionComparator.isNewer("1.2", "1.2.3"))
        assertFalse(VersionComparator.isNewer("1.2.3.4", "1.2.3"))
    }

    @Test
    fun `normalize 去掉前导零与 v 前缀`() {
        assertEquals("1.2.3", VersionComparator.normalize("01.02.03"))
        assertEquals("1.2.3", VersionComparator.normalize("v1.2.3"))
        assertEquals("0.0.4", VersionComparator.normalize("00.00.04"))
    }

    @Test
    fun `normalize 遇到认不出来的原样返回`() {
        assertEquals("nightly", VersionComparator.normalize("nightly"))
    }
}
