import java.time.Instant
import java.util.Properties

plugins {
    // 约定插件：统一编译目标、静态检查配置
    id("jizhi.android.application")
    id("jizhi.detekt")

    // 插件实现构件都在 buildSrc 的 classpath 上，这里用不带版本的 id 引用
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")

    // Roborazzi 直接引用（而不是走约定插件）：
    // 模块里要用它的类型化访问器 roborazzi { } 来指定基线图目录
    id("io.github.takahirom.roborazzi")

    // Baseline Profile 的「生产端」：在 :app 上生成 generateBaselineProfile 任务，
    // 把 :baselineprofile 模块采集到的热路径合并进 APK
    id("androidx.baselineprofile")
}

// ========== 签名配置 ==========

// 签名信息一律来自根目录的 keystore.properties（该文件不入库，见 .gitignore）。
// 本地构建：cp keystore.properties.example keystore.properties 后填入实际值。
// CI 构建：由 workflow 从 secrets 生成 keystore.properties。
// 两者都缺失时：release 产出未签名 APK，debug 使用默认 debug 签名。
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}
val releaseStoreFile = keystoreProps.getProperty("storeFile")
    ?.takeIf { it.isNotBlank() }
    ?.let { rootProject.file(it) }
    ?.takeIf { it.exists() }

// ========== 版本号计算 ==========

// 计算 versionName：规则与 GitHub workflow Calculate next tag 相同。
//
// 不能用 `git describe`：远端 tag（v0.0.1 / 00.00.01）都指向 master
// 这条独立历史线，与 main 没有共同祖先，describe 会失败并回退到 0.00.00。
// 改为取所有 x.y.z（可带 v 前缀）tag 中版本号最大的一个，与历史线无关。
//
// 用 providers.exec 而不是 ProcessBuilder —— Gradle 11 起禁止在配置阶段
// 直接启动外部进程，ProviderFactory.exec 是官方认可的取法。
val gitTagsProvider = providers.exec {
    commandLine("git", "tag", "--list")
    workingDir(rootDir)
    isIgnoreExitValue = true
}.standardOutput.asText

val versionNameProvider = gitTagsProvider.map { tagOutput ->
    val allTags = tagOutput.lineSequence()
        .map { it.trim() }
        .filter { it.matches(Regex("""v?\d+\.\d+\.\d+""")) }
        .toList()

    // 按数值比较 x.y.z，而不是字符串序（否则 0.0.9 > 0.0.10）
    val lastTag = allTags.maxByOrNull { tag ->
        val parts = tag.removePrefix("v").split(".")
        val x = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val y = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val z = parts.getOrNull(2)?.toIntOrNull() ?: 0
        x * 10_000 + y * 100 + z
    } ?: "0.00.00"

    // 仓库里同时存在 `v0.0.1` 和 `00.00.01` 两种 tag 写法，统一去掉 v 前缀，
    // 否则 `v1.2.3` 的主版本号会被 toIntOrNull() 解析成 0
    val parts = lastTag.removePrefix("v").split(".")
    val x = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val y = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val z = parts.getOrNull(2)?.toIntOrNull() ?: 0

    // Increment z
    var newZ = z + 1
    var newY = y
    var newX = x

    // Handle overflow (max 99)
    if (newZ >= 100) {
        newZ = 0
        newY = y + 1
    }
    if (newY >= 100) {
        newY = 0
        newX = x + 1
    }
    if (newX >= 100) {
        newX = 99
        newY = 99
        newZ = 99
    }

    String.format("%02d.%02d.%02d", newX, newY, newZ)
}

// versionCode：Unix 时间戳（秒）
val versionCodeProvider = provider {
    Instant.now().epochSecond
}

android {
    namespace = "com.jizhi"

    defaultConfig {
        applicationId = "com.jizhi"
        versionCode = versionCodeProvider.get().toInt()
        versionName = versionNameProvider.get()

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            // 没有 keystore.properties 时为 null —— 产出未签名 APK
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            // debug 必须用 AGP 默认的 debug 签名。
            // 若跟着 release 走，在缺少 keystore.properties 时会取到 null，
            // 连 debug 包也变成未签名 —— 那样根本装不上。
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // xCrash 需要保留的 native 库
        jniLibs {
            useLegacyPackaging = true
        }
    }
    // Baseline Profile：把 :baselineprofile 模块采集到的热路径合并进 APK
    baselineProfile {
        from(project(":baselineprofile"))
    }
    // Robolectric 需要合并后的资源与清单，才能在 JVM 上跑 ViewModel 单元测试
    // （isIncludeAndroidResources 由 jizhi.android.application 约定插件统一设置）
    testOptions {
        unitTests {
            // Robolectric 的 native runtime（Skia / SQLite）按沙箱类加载器加载；
            // 同一个 JVM 里跑多个测试类时，后创建的沙箱会复用已加载的 native 库，
            // 偶发 UnsatisfiedLinkError（RenderNodeNatives / SQLiteConnectionNatives）。
            // 每个测试类单独 fork 一个 JVM，隔离 native runtime 的加载状态。
            all { it.forkEvery = 1 }
        }
    }
    sourceSets {
        // 单元测试与 instrumented 测试共享测试夹具（假数据源等）
        // AGP 9 自带 Kotlin 支持后，Kotlin 源目录要与 java 源目录分开声明
        // （AGP 9 起 srcDir 已废弃，改用 directories 集合）
        getByName("test").apply {
            java.directories.add("src/sharedTest/java")
            kotlin.directories.add("src/sharedTest/java")
        }
        getByName("androidTest").apply {
            java.directories.add("src/sharedTest/java")
            kotlin.directories.add("src/sharedTest/java")
        }
    }
}

// 基线图放在源码目录里，随代码一起提交 ——
// 放在 build/ 下每次都要重新生成，也就失去了「回归对比」的意义。
roborazzi {
    outputDir.set(file("$projectDir/src/test/screenshots"))
}

dependencies {
    // detekt-formatting：ktlint 的格式规则（未用 import、重复 import、缩进等）
    detektPlugins(libs.detekt.formatting)

    // 截图测试（视觉回归）
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)

    // 截图测试要跑 Compose：需要测试规则与 AndroidJUnit4 落在单元测试源集上
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.junit)
    // 模块依赖
    implementation(project(":core:model"))
    implementation(project(":core:data"))

    // AndroidX Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Hilt 依赖注入
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.hilt.compiler)

    // WorkManager 后台任务
    implementation(libs.work.runtime.ktx)

    // App Startup 启动优化
    implementation(libs.startup.runtime)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Room 数据库
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Retrofit 网络请求
    implementation(libs.retrofit)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)

    // Serialization —— 主题配置的种子色持久化
    implementation(libs.kotlinx.serialization.json)

    // Glance AppWidget
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)

    // 测试
    testImplementation(libs.junit)
    // ViewModel 单元测试：Robolectric 提供 Android 运行时，
    // coroutines-test 提供可控调度器（配合注入的 @IoDispatcher 使用）
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Debug 构建完成后自动安装到模拟器
afterEvaluate {
    tasks.named("assembleDebug") {
//        finalizedBy("installDebug")
    }
}

// ========== APK 输出文件名配置 ==========
// 规则：JiZhi-$versionName-$versionCode-$buildType.apk
// 不用括号：括号在 GitHub Release 资产的下载 URL 中需要转义，
// 部分下载器因此拿不到文件。
//
// AGP 9 移除了 android.applicationVariants，改用 androidComponents 的
// onVariants 回调 —— 每个 variant 的输出在这里命名。
androidComponents {
    onVariants(selector().all()) { variant ->
        variant.outputs.forEach { output ->
            output.outputFileName =
                "JiZhi-${versionNameProvider.get()}-${versionCodeProvider.get()}-" +
                    "${variant.buildType ?: "release"}.apk"
        }
    }
}
