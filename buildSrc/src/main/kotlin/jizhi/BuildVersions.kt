package jizhi

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension

/**
 * 根项目的版本目录（gradle/libs.versions.toml）。
 *
 * 约定插件是预编译脚本插件，拿不到 `libs.` 类型安全访问器
 * （那是给 build 脚本用的），所以在运行时按名字取。
 */
internal val Project.versionCatalog: VersionCatalog
    get() = extensions.getByType(VersionCatalogsExtension::class.java).named("libs")

/** 取版本号字符串，例如 "37" */
internal fun VersionCatalog.version(alias: String): String =
    findVersion(alias).get().requiredVersion

/** 取版本号整数，例如 37 */
internal fun VersionCatalog.intVersion(alias: String): Int =
    version(alias).toInt()
