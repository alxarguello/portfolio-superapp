plugins {
    id("superapp.kotlin-library")
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.test)
    implementation(project(":lib:storage-api"))
    implementation(project(":lib:network-api"))
    implementation(project(":lib:auth-api"))
    implementation(project(":lib:observability"))
    implementation(project(":lib:feature-flags"))

    // JUnit 4 lives here for TestDispatcherRule -- the standard coroutine
    // test rule is built on JUnit 4's TestRule API.
    implementation("junit:junit:4.13.2")

    testImplementation(libs.kotlinx.coroutines.test)
}
