// Convention plugin for Android library modules that don't need Compose/Hilt.
// Used by every -impl module without UI (auth-impl, network-impl,
// navigation-impl, storage-impl), :lib:rn-bridge, and :benchmark.
//
// What this plugin owns:
//   - android-library + kotlin-android plugins
//   - compileSdk / minSdk pinned to the project-wide values
//   - Java 17 / Kotlin jvmTarget = 17
//   - JUnit 5 platform wiring for tests
// What modules still own:
//   - their own `namespace`
//   - any extra plugins (KSP for Room, kotlin.plugin.compose for rn-bridge, ...)
//   - all dependencies

import com.android.build.gradle.LibraryExtension
import org.gradle.accessors.dm.LibrariesForLibs
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

val libs = the<LibrariesForLibs>()

extensions.configure<LibraryExtension> {
    compileSdk = 35
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

extensions.configure<KotlinAndroidProjectExtension> {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    "testImplementation"(libs.junit5.api)
    "testRuntimeOnly"(libs.junit5.engine)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
