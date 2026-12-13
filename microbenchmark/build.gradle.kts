// JVM microbenchmarks (kotlinx-benchmark / JMH) for pure Kotlin logic. Not part of check or assemble.
// Run: ./gradlew :microbenchmark:smokeBenchmark (short) or :microbenchmark:benchmark (full).
// When a pure Kotlin module exists (core:domain, core:common), apply tachi.jvm.benchmark there instead.
plugins {
    alias(libs.plugins.tachi.kotlin.jvm)
    alias(libs.plugins.tachi.jvm.benchmark)
}
