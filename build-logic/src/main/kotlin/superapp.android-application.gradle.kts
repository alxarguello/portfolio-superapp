// Convention plugin for the :app module.
// Owns everything superapp.android-feature owns, plus the application-only bits.
//
// What this plugin owns:
//   - android-application + kotlin-android + Compose + KSP + Hilt plugins
//   - compileSdk / minSdk / targetSdk pinned to project-wide values
//   - Java 17 / Kotlin jvmTarget = 17
//   - buildFeatures.compose = true
//   - androidJUnitRunner as the default instrumentation runner
// What :app still owns:
//   - applicationId / namespace / versionCode / versionName
//   - buildTypes (release minify + proguard)
//   - all dependencies

import com.android.build.gradle.internal.dsl.BaseAppModuleExtension
import org.gradle.accessors.dm.LibrariesForLibs
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

@Suppress("UNUSED_VARIABLE")
val libs = the<LibrariesForLibs>()

extensions.configure<BaseAppModuleExtension> {
    compileSdk = 35
    defaultConfig {
        minSdk = 26
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

extensions.configure<KotlinAndroidProjectExtension> {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
