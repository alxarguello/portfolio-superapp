plugins {
    id("superapp.kotlin-library")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)

    // junit5.params is module-specific (parametrized intent round-trip tests).
    testImplementation(libs.junit5.params)
}
