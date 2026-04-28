plugins {
    id("superapp.android-application")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.demo.superapp"

    defaultConfig {
        applicationId = "com.demo.superapp"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    // Module dependencies
    implementation(project(":lib:navigation-api"))
    implementation(project(":lib:navigation-impl"))
    implementation(project(":lib:auth-api"))
    implementation(project(":lib:auth-impl"))
    implementation(project(":lib:network-api"))
    implementation(project(":lib:network-impl"))
    implementation(project(":lib:storage-api"))
    implementation(project(":lib:storage-impl"))
    implementation(project(":lib:observability"))
    implementation(project(":lib:feature-flags"))
    implementation(project(":lib:rn-bridge"))

    // Vertical modules
    implementation(project(":vertical:sendmoney"))
    implementation(project(":vertical:payment"))
    implementation(project(":vertical:shop"))
    implementation(project(":vertical:contacts"))
    implementation(project(":vertical:trading"))
    implementation(project(":vertical:settings"))

    // AndroidX Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.navigation.compose)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Storage (Room + DataStore for AppDatabase provider)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)

    // Serialization (for NavigationIntent decoding)
    implementation(libs.kotlinx.serialization.json)

    // Ktor -- :app references HttpClient/CIO/ContentNegotiation/Logging directly
    // in NetworkModule's @Provides. Kept as implementation here (not api in
    // network-impl) so verticals don't get Ktor on their classpath transitively.
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.client.logging)
}
