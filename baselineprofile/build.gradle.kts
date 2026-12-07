plugins {
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.jizhi.baselineprofile"
    compileSdk = 37
    // API 37 的小版本：Compose 1.13.1 起要求 compileSdk 37.1+
    compileSdkMinor = 2

    defaultConfig {
        // macrobenchmark 需要 API 28+（ART 的 profile 采集能力）
        minSdk = 28
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // 被测的目标应用
    targetProjectPath = ":app"

    baselineProfile {
        // 只用已连接的设备 —— 不自动下载模拟器镜像（省磁盘，也更接近真机）
        useConnectedDevices = true
    }
}

dependencies {
    implementation(libs.junit)
    implementation(libs.androidx.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.benchmark.macro.junit4)
}
