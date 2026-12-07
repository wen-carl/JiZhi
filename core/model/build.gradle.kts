plugins {
    // 约定插件：统一 JVM 工具链、静态检查配置
    id("jizhi.kotlin.jvm")
    id("jizhi.detekt")

    // 插件实现构件都在 buildSrc 的 classpath 上，这里用不带版本的 id 引用
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    // detekt-formatting：ktlint 的格式规则（未用 import、重复 import、缩进等）
    detektPlugins(libs.detekt.formatting)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(kotlin("test"))
}
