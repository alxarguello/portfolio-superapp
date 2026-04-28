plugins {
    id("superapp.android-library")
}

android {
    namespace = "com.demo.lib.auth.impl"
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(project(":lib:auth-api"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.security.crypto)

    testImplementation(libs.kotlinx.coroutines.test)
}
