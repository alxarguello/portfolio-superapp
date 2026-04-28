plugins {
    id("superapp.android-feature")
}

android {
    namespace = "com.demo.vertical.shop"
}

dependencies {
    implementation(project(":lib:storage-api"))
    implementation(project(":lib:storage-impl"))

    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    implementation(libs.androidx.room.paging)

    testImplementation(project(":lib:storage-impl"))
    testImplementation(project(":lib:network-api"))
    testImplementation(project(":test-shared"))
    testImplementation(libs.androidx.paging.runtime)
    testImplementation(libs.androidx.paging.testing)
}
