plugins {
    // 约定插件：统一编译目标、静态检查配置
    id("jizhi.android.library")
    id("jizhi.detekt")

    // 插件实现构件都在 buildSrc 的 classpath 上，这里用不带版本的 id 引用
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.jizhi.core.data"

    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }

    buildFeatures {
        buildConfig = true
    }

    // Room schema 导出目录
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
        arg("room.incremental", "true")
    }
}

// 本模块没有 androidTest 源文件。AGP 仍会生成一个测试 APK，
// 但它缺少 runner 依赖 —— 设备上会报 ClassNotFoundException。
androidComponents {
    beforeVariants(selector().all()) { variant ->
        variant.enableAndroidTest = false
    }
}


dependencies {
    // detekt-formatting：ktlint 的格式规则（未用 import、重复 import、缩进等）
    detektPlugins(libs.detekt.formatting)
    implementation(project(":core:model"))

    implementation(libs.androidx.core.ktx)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    // Material 官方色彩算法（HCT）—— 仅 theme/TonalSchemeBuilder 使用
    implementation(libs.material)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)

    // Test
    testImplementation(libs.junit)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    // 网络层测试：本地假服务器，不打真实网络
    testImplementation(libs.mockwebserver)

    // Room 迁移测试（JVM + Robolectric）
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
