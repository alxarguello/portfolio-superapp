plugins {
    id("superapp.android-feature")
}

android {
    namespace = "com.demo.vertical.contacts"
}

dependencies {
    implementation(project(":lib:storage-api"))
    implementation(project(":lib:storage-impl"))

    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)

    testImplementation(project(":lib:storage-impl"))
    testImplementation(libs.androidx.room.runtime)
    testImplementation(libs.androidx.room.ktx)
    testImplementation(libs.androidx.paging.testing)
}
