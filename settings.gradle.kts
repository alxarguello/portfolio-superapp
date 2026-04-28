pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    //Do not allow repositories inside individual modules
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "superapp-demo"

include(":app")

// API library modules (pure Kotlin interfaces)
include(":lib:navigation-api", ":lib:navigation-impl")
include(":lib:auth-api", ":lib:auth-impl")
include(":lib:network-api", ":lib:network-impl")
include(":lib:storage-api", ":lib:storage-impl")
include(":lib:rn-bridge")
include(":lib:observability")
include(":lib:feature-flags")

// Vertical feature modules
include(":vertical:sendmoney", ":vertical:payment")
include(":vertical:shop", ":vertical:contacts")
include(":vertical:trading")
include(":vertical:settings")

// Test and performance
include(":test-shared")
include(":benchmark")
