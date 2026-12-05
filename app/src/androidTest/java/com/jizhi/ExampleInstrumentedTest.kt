package com.jizhi

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext

        // debug 构建带 applicationIdSuffix=".debug"，故比较时去掉后缀
        assertEquals("com.jizhi", appContext.packageName.removeSuffix(".debug"))
    }

    @Test
    fun 应用包名与测试包名不同() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val testContext = InstrumentationRegistry.getInstrumentation().context

        assertTrue("测试 APK 与被测 APK 应属不同包", appContext.packageName != testContext.packageName)
    }
}
