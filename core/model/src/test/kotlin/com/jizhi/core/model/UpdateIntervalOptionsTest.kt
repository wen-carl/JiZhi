package com.jizhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateIntervalOptionsTest {

    @Test
    fun `15 分钟档换算为 15 分钟`() {
        // 此前按小时取整会得到 0 小时，WorkManager 直接抛 IllegalArgumentException
        assertEquals(15, UpdateIntervalOptions.toMinutes(0.25f))
    }

    @Test
    fun `30 分钟档换算为 30 分钟`() {
        assertEquals(30, UpdateIntervalOptions.toMinutes(0.5f))
    }

    @Test
    fun `小时档按 60 倍换算`() {
        assertEquals(60, UpdateIntervalOptions.toMinutes(1f))
        assertEquals(120, UpdateIntervalOptions.toMinutes(2f))
        assertEquals(180, UpdateIntervalOptions.toMinutes(3f))
        assertEquals(360, UpdateIntervalOptions.toMinutes(6f))
        assertEquals(480, UpdateIntervalOptions.toMinutes(8f))
        assertEquals(1440, UpdateIntervalOptions.toMinutes(24f))
    }

    @Test
    fun `低于下限的值被钳制到 15 分钟`() {
        assertEquals(15, UpdateIntervalOptions.toMinutes(0.01f))
        assertEquals(15, UpdateIntervalOptions.toMinutes(0f))
    }

    @Test
    fun `换算结果不会小于 WorkManager 的下限`() {
        UpdateIntervalOptions.options
            .filter { it.first > 0 }
            .forEach { (hours, _) ->
                assertTrue(
                    "$hours 小时换算后应不少于 15 分钟",
                    UpdateIntervalOptions.toMinutes(hours) >= UpdateIntervalOptions.MIN_INTERVAL_MINUTES
                )
            }
    }
}
