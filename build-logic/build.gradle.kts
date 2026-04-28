plugins {
    `kotlin-dsl`
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
}

dependencies {
    // Plugin classpath -- pulls the Gradle plugin marker artifacts so precompiled
    // script plugins below can apply them by id.
    implementation(libs.android.gradle.plugin)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.ksp.gradle.plugin)
    implementation(libs.hilt.gradle.plugin)
    implementation(libs.compose.compiler.gradle.plugin)

    // Exposes the generated `LibrariesForLibs` accessor so precompiled scripts
    // can reference `libs.foo.bar` exactly like any module build.gradle.kts does.
    // Workaround tracked at https://github.com/gradle/gradle/issues/15383.
    implementation(files(libs.javaClass.superclass.protectionDomain.codeSource.location))
}
