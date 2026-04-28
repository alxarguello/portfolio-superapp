plugins {
    id("superapp.android-feature")
}

android {
    namespace = "com.demo.vertical.payment"
}

dependencies {
    implementation(project(":lib:storage-api"))
    implementation(project(":lib:network-api"))
}
