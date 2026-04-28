// Convention plugin for pure-JVM Kotlin library modules.
// Used by every -api module, observability, feature-flags, and test-shared.
//
// What this plugin owns:
//   - Kotlin/JVM plugin and Java toolchain pinned to 17
//   - JUnit 5 platform wiring for tests
// What modules still own:
//   - their own dependencies (this plugin adds none)
//   - any extra plugins (e.g. kotlinx-serialization on navigation-api)

import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    id("org.jetbrains.kotlin.jvm")
}

val libs = the<LibrariesForLibs>()

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
}

dependencies {
    "testImplementation"(libs.junit5.api)
    "testRuntimeOnly"(libs.junit5.engine)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
