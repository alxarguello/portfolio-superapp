plugins {
    id("superapp.kotlin-library")
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    implementation(project(":lib:network-api"))
}
