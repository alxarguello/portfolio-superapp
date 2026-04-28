plugins {
    id("superapp.android-library")
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.demo.lib.storage.impl"
    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(project(":lib:storage-api"))
    implementation(project(":lib:network-api"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.room.paging)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(project(":test-shared"))
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.room.ktx)
}
