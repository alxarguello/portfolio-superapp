plugins {
    id("superapp.android-library")
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

// rn-bridge is the only Android library that ships Compose UI (ReactNativeScreen).
// It's not a feature module (no Hilt, no nav-api dep) so it stays on the
// android-library convention plugin and opts into Compose locally.
//
// OTA-side dep: kotlinx-serialization-json for BundleManifest decoding.
// The OTA pipeline runs synchronously via BundleUpdateService called from
// the Settings VM — no WorkManager wrapper here.
android {
    namespace = "com.demo.lib.rnbridge"
    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":lib:network-api"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlinx.coroutines.test)
}
