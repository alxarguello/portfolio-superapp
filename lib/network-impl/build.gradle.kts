plugins {
    id("superapp.android-library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.demo.lib.network.impl"
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(project(":lib:network-api"))
    implementation(project(":lib:auth-api"))
    implementation(project(":lib:storage-api"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    // Ktor HTTP client (CIO engine for Android/JVM; Darwin engine swap-in for iOS port)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.client.logging)

    testImplementation(project(":test-shared"))
    testImplementation(libs.junit5.params)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
}
