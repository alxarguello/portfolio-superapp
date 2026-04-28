// Build-logic is a separate, included build that compiles the convention plugins
// applied by every app module. It uses the same version catalog as the rest of
// the project so plugin versions stay in lock-step.

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
