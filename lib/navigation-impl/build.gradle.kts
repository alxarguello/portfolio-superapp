plugins {
    id("superapp.android-library")
}

android {
    namespace = "com.demo.lib.navigation.impl"
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(project(":lib:navigation-api"))
    implementation(libs.androidx.navigation.compose)
}
