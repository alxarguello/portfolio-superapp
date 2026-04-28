// Convention plugin for vertical feature modules.
// Used by every :vertical:* module.
//
// What this plugin owns (in addition to everything superapp.android-library owns):
//   - kotlin.plugin.compose, KSP, and Hilt plugins
//   - buildFeatures.compose = true
//   - The standard feature dependency surface: Compose UI + Material3,
//     navigation-compose, lifecycle-runtime/viewmodel-compose, Hilt + hilt-nav
//   - The cross-vertical seam: :lib:navigation-api, :lib:rn-bridge,
//     :lib:observability, :lib:feature-flags
//   - The standard feature test surface: :test-shared + junit5 + coroutines-test
//     + turbine
// What modules still own:
//   - their own `namespace`
//   - module-specific deps (e.g. Paging for contacts, storage-impl for trading)

import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.gradle.LibraryExtension
import org.gradle.accessors.dm.LibrariesForLibs
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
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
    buildFeatures {
        compose = true
    }
    // Return default values from android.* stubs in host JVM unit tests so
    // libraries that call into android.util.Log (e.g. androidx.paging) don't
    // throw "Method ... not mocked". Real Android framework behavior is
    // covered by instrumented tests when needed.
    //
    // isIncludeAndroidResources = true is required for Robolectric-driven
    // Compose UI tests: the merged manifest, resources, and asset table need
    // to be on the test classpath for ComposeContentTestRule to inflate the
    // host activity.
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }
}

extensions.configure<KotlinAndroidProjectExtension> {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Compose UI tests rely on `ui-test-manifest` shipping a ComponentActivity
// in the merged manifest. That dependency only ships under
// `debugImplementation` (so its manifest never bleeds into release AARs),
// which means `testReleaseUnitTest` would crash with "Unable to resolve
// activity". Release unit tests on a library module exercise the same
// bytecode as debug unit tests, so we disable the release flavor here and
// rely on `testDebugUnitTest` (which is what `./gradlew test` already runs
// transitively for every feature module).
extensions.configure<LibraryAndroidComponentsExtension> {
    beforeVariants { variant ->
        if (variant.buildType == "release") {
            variant.enableUnitTest = false
        }
    }
}

dependencies {
    // Cross-vertical seam every feature module talks through.
    "implementation"(project(":lib:navigation-api"))
    "implementation"(project(":lib:rn-bridge"))
    "implementation"(project(":lib:observability"))
    "implementation"(project(":lib:feature-flags"))

    // Compose
    "implementation"(platform(libs.androidx.compose.bom))
    "implementation"(libs.androidx.compose.ui)
    "implementation"(libs.androidx.compose.material3)
    "implementation"(libs.androidx.navigation.compose)

    // Lifecycle
    "implementation"(libs.androidx.lifecycle.runtime.compose)
    "implementation"(libs.androidx.lifecycle.viewmodel.compose)

    // Hilt
    "implementation"(libs.hilt.android)
    "ksp"(libs.hilt.android.compiler)
    "implementation"(libs.hilt.navigation.compose)

    // Test surface
    "testImplementation"(project(":test-shared"))
    "testImplementation"(libs.junit5.api)
    "testRuntimeOnly"(libs.junit5.engine)
    "testImplementation"(libs.kotlinx.coroutines.test)
    "testImplementation"(libs.turbine)

    // Compose UI test surface — JUnit4-based ComposeTestRule runs alongside
    // JUnit5 via the Vintage engine, so feature modules can write semantics-
    // based UI assertions without leaving the JVM (Robolectric supplies the
    // Android framework). createComposeRule() inflates a hidden
    // ComponentActivity, so ui-test-manifest must be on the debug variant
    // for its <activity> declaration to merge into the unit-test manifest.
    "testImplementation"(libs.junit4)
    "testRuntimeOnly"(libs.junit5.vintage.engine)
    "testImplementation"(libs.robolectric)
    "testImplementation"(libs.androidx.test.core)
    "testImplementation"(libs.androidx.test.ext.junit)
    "testImplementation"(platform(libs.androidx.compose.bom))
    "testImplementation"(libs.androidx.compose.ui.test.junit4)
    "debugImplementation"(libs.androidx.compose.ui.test.manifest)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
