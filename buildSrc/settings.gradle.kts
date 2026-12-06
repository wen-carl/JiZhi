// buildSrc 是一个独立的构建。
//
// 它复用根项目的版本目录（gradle/libs.versions.toml），
// 这样「插件版本」和「依赖版本」写在同一张表里，不会各写一份然后走偏。
dependencyResolutionManagement {
    repositories {
        maven { url = uri("https://mirrors.tencent.com/nexus/repository/maven-public/") }
        maven { url = uri("https://mirrors.tencent.com/nexus/repository/gradle-plugins/") }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
