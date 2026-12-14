plugins {
    alias(libs.plugins.tachi.kotlin.jvm)
}

dependencies {
    compileOnly(libs.ktlint.rule.engine.core)
    compileOnly(libs.ktlint.cli.ruleset.core)

    testImplementation(libs.ktlint.test)
    testImplementation(libs.ktlint.rule.engine.core)
    testImplementation(libs.ktlint.cli.ruleset.core)
    testRuntimeOnly(libs.slf4j.nop)
}
