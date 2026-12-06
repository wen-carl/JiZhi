package com.jizhi.baselineprofile

import android.content.Context
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Baseline Profile 采集
 *
 * 采集的是「应用自己的」热路径 —— 各 AndroidX 库自带的 profile
 * 由 AGP 自动合并进 APK（release 包里的 assets/dexopt/baseline.prof 就是它们），
 * 这里补上只有本应用才有的部分。
 *
 * ## 怎么跑
 *
 * 需要**真机**（或已 root 的模拟器）与 release 签名：
 *
 * ```bash
 * ./gradlew :app:generateBaselineProfile
 * ```
 *
 * 产物写到 app/src/main/baseline-prof.txt —— 那是「期望值」，要随代码一起提交。
 *
 * 设备连不上时可加 --androidx.benchmark.suppressErrors=EMULATOR
 * （实测数据不准，只建议调试时用）。
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    /**
     * 启动路径 —— 收益最大的一段
     *
     * includeInStartupProfile = true 让这一轮同时进入「启动 profile」，
     * 安装后首次启动就能直接用上 AOT 编译好的代码。
     */
    @Test
    fun 启动主屏() = baselineProfileRule.collect(
        packageName = PACKAGE_NAME,
        includeInStartupProfile = true
    ) {
        pressHome()
        startActivityAndWait()
        // 等界面真的画出来（按包名找任意节点，不依赖文案，不受系统语言影响）
        device.wait(Until.hasObject(By.pkg(PACKAGE_NAME).depth(0)), 10_000)
    }

    /**
     * 常用路径 —— 历史页与设置页
     *
     * 按钮的无障碍标签是本地化文案，所以从**被测应用自己的资源**里取，
     * 换系统语言也不会找不到按钮。
     */
    @Test
    fun 翻阅历史与设置() = baselineProfileRule.collect(packageName = PACKAGE_NAME) {
        startActivityAndWait()
        device.wait(Until.hasObject(By.pkg(PACKAGE_NAME).depth(0)), 10_000)

        device.findObject(By.desc(targetAppString("content_description_history")))?.click()
        device.wait(Until.hasObject(By.pkg(PACKAGE_NAME).depth(0)), 5_000)
        device.pressBack()

        device.findObject(By.desc(targetAppString("content_description_settings")))?.click()
        device.wait(Until.hasObject(By.pkg(PACKAGE_NAME).depth(0)), 5_000)
        device.pressBack()
    }

    /**
     * 取被测应用里的字符串资源
     *
     * 注意不能直接用 targetContext —— 它的 packageName 是 benchmark 自己，
     * 按包名查资源会查不到。要显式按被测应用的包名开一个上下文。
     * 这样取到的文案也是**按设备当前语言**解析的，换语言也不会失效。
     */
    private fun targetAppString(name: String): String {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val target = instrumentation.targetContext.createPackageContext(
            PACKAGE_NAME,
            Context.CONTEXT_IGNORE_SECURITY
        )
        val id = target.resources.getIdentifier(name, "string", PACKAGE_NAME)
        check(id != 0) { "被测应用里找不到字符串资源 $name" }
        return target.resources.getString(id)
    }

    private companion object {
        /** release 变体的 applicationId（debug 带 .debug 后缀） */
        const val PACKAGE_NAME = "com.jizhi"
    }
}
