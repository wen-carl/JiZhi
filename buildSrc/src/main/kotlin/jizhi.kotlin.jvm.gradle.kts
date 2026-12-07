import jizhi.intVersion
import jizhi.versionCatalog
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

plugins {
    id("org.jetbrains.kotlin.jvm")
}

val libs = project.versionCatalog

extensions.configure<KotlinJvmProjectExtension> {
    jvmToolchain(libs.intVersion("jvmTarget"))
}
