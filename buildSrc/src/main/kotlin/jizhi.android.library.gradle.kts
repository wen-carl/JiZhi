import jizhi.intVersion
import jizhi.version
import jizhi.versionCatalog
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

plugins {
    id("com.android.library")
}

val libs = project.versionCatalog

// 与 jizhi.android.application 共用同一套编译目标与检查设置
android {
    compileSdk = libs.intVersion("compileSdk")
    compileSdkMinor = libs.intVersion("compileSdkMinor")

    defaultConfig {
        minSdk = libs.intVersion("minSdk")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
    }

    // Robolectric 需要合并后的资源与清单，才能在 JVM 上跑 Room 迁移测试
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

// Kotlin 字节码目标与 Java 对齐
extensions.configure<KotlinAndroidProjectExtension> {
    compilerOptions {
        jvmTarget.set(JvmTarget.fromTarget(libs.version("jvmTarget")))
    }
}
