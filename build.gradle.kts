// 根构建文件 - 全局配置
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    // KSP 与 Hilt 必须声明在同一 scope，否则 Gradle 9 / AGP 9 下
    // 两者位于不同 classloader，Hilt 会找不到 KSP 的任务类
    // （https://github.com/google/dagger/issues/3965）
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}

