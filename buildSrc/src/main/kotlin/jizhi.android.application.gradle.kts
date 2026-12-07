import jizhi.intVersion
import jizhi.version
import jizhi.versionCatalog
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

plugins {
    id("com.android.application")
}

val libs = project.versionCatalog

// AGP 9 的新 DSL：compileSdk / defaultConfig / lint 这些的取值全部来自版本目录，
// 模块里不再各写一遍。
android {
    compileSdk = libs.intVersion("compileSdk")
    compileSdkMinor = libs.intVersion("compileSdkMinor")

    defaultConfig {
        minSdk = libs.intVersion("minSdk")
        targetSdk = libs.intVersion("targetSdk")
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

    // Robolectric 需要合并后的资源与清单，才能在 JVM 上跑 ViewModel 单元测试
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
