plugins {
    alias(libs.plugins.detekt)

    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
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
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(kotlin("test"))
}
