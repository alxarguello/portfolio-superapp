plugins {
    id("superapp.android-feature")
}

android {
    namespace = "com.demo.vertical.settings"
}

dependencies {
    implementation(project(":lib:storage-api"))
    implementation(project(":lib:rn-bridge"))

    // Settings is the only vertical that writes BottomNavConfig directly to DataStore.
    implementation(libs.androidx.datastore.preferences)
}
