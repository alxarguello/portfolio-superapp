plugins {
    id("superapp.android-feature")
}

android {
    namespace = "com.demo.vertical.trading"
}

dependencies {
    implementation(project(":lib:storage-api"))
    implementation(project(":lib:network-api"))

    implementation(libs.kotlinx.coroutines.android)
}
