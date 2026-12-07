// 根构建文件 —— 全局配置。
//
// 这里刻意不声明任何插件。
//
// 所有 Gradle 插件都在 buildSrc 里解析（见 buildSrc/build.gradle.kts），
// 模块的 plugins {} 块用不带版本的 id(...) 引用它们。
//
// 原因：Gradle 的插件 classpath 分两个作用域 —— 根项目的 buildscript classpath，
// 与 buildSrc 的 classpath。两者是不同的 classloader。
// 同一个插件若同时出现在两边就会各有一份类，Kotlin / AGP / KSP / Hilt 之间会互相
// 「找不到对方的类」——典型症状是 Hilt 报
// "The KSP plugin was detected to be applied but its task class could not be found"。
