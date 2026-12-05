import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.detekt)

    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

android {
    namespace = "com.jizhi.core.data"
    compileSdk = 37
    // API 37 的小版本：Compose 1.13.1 起要求 compileSdk 37.1+
    compileSdkMinor = 2

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    // Room schema 导出目录
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
        arg("room.incremental", "true")
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
    }

    // Robolectric 需要合并后的资源与清单才能跑 Room 迁移测试
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

// 本模块没有 androidTest 源文件。AGP 仍会生成一个测试 APK，
// 但它缺少 runner 依赖 —— 设备上会报 ClassNotFoundException。
androidComponents {
    beforeVariants(selector().all()) { variant ->
        variant.enableAndroidTest = false
    }
}


detekt {
    // 以 detekt 自带的默认规则集为底，再叠加 config/detekt/detekt.yml 的调整
    buildUponDefaultConfig = true
    allRules = false
    autoCorrect = false
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    // 存量欠账收编进 baseline：CI 只阻断新增问题，
    // 而存量问题被逐条记下来、随重构逐步消除
    baseline = file("config/detekt/baseline.xml")
    reports {
        html.required.set(true)
        xml.required.set(true)
        txt.required.set(false)
        sarif.required.set(false)
        md.required.set(false)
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
    // Room 迁移测试（JVM + Robolectric）
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
