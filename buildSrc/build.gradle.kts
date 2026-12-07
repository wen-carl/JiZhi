plugins {
    `kotlin-dsl`
}

// 约定插件要配置这些插件的扩展（AGP 的 android {}、detekt 的 detekt {}……），
// 所以它们的实现构件必须出现在 buildSrc 的 classpath 上。
//
// 【为什么所有插件都集中在这里解析】
// Gradle 的插件 classpath 分两个作用域：根项目的 buildscript classpath，
// 以及 buildSrc 的 classpath。两者是不同的 classloader。
// 同一个插件若同时出现在两边，就会各有一份类，
// Kotlin / AGP / KSP / Hilt 之间会互相「找不到对方的类」——
// 典型症状是 Hilt 报 "The KSP plugin was detected to be applied but its task class could not be found"。
//
// 所以：凡是本项目用到的 Gradle 插件，一律只在 buildSrc 里解析一次；
// 模块的 plugins {} 块里用不带版本的 id(...) 引用它们。
//
// 坐标写在这里而不是版本目录，是因为版本目录的嵌套访问器命名不可靠
// （别名 android-gradle-plugin 生成的访问器是 libs.android.gradle，末段会被丢掉），
// 而版本号仍然取自版本目录，只有一处可改。
dependencies {
    // 插件 id: com.android.application / com.android.library
    implementation("com.android.tools.build:gradle:${libs.versions.agp.get()}")

    // 插件 id: org.jetbrains.kotlin.jvm
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")

    // 插件 id: org.jetbrains.kotlin.plugin.compose
    implementation("org.jetbrains.kotlin:compose-compiler-gradle-plugin:${libs.versions.kotlin.get()}")

    // 插件 id: org.jetbrains.kotlin.plugin.serialization
    implementation("org.jetbrains.kotlin:kotlin-serialization:${libs.versions.kotlin.get()}")

    // 插件 id: com.google.devtools.ksp
    implementation("com.google.devtools.ksp:symbol-processing-gradle-plugin:${libs.versions.ksp.get()}")

    // 插件 id: com.google.dagger.hilt.android
    implementation("com.google.dagger:hilt-android-gradle-plugin:${libs.versions.hilt.get()}")

    // 插件 id: io.gitlab.arturbosch.detekt
    implementation("io.gitlab.arturbosch.detekt:detekt-gradle-plugin:${libs.versions.detekt.get()}")

    // 插件 id: io.github.takahirom.roborazzi
    implementation("io.github.takahirom.roborazzi:roborazzi-gradle-plugin:${libs.versions.roborazzi.get()}")

    // 插件 id: androidx.baselineprofile（:baselineprofile 模块用）
    implementation(
        "androidx.benchmark:benchmark-baseline-profile-gradle-plugin:${libs.versions.benchmark.get()}"
    )
}
