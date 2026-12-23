buildscript {
    dependencies {
        // The Android plugin brings its own Kotlin. This picks the version from libs.versions.toml instead.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}

tasks.register<SetupTask>("setup") {
    description = "Gives the app its name, package ID, colour and icon. Used by ./start."
    root.set(layout.projectDirectory)
}

tasks.register<NextVersionTask>("nextVersion") {
    description = "Raises the version in app.properties. Used by ./release."
    root.set(layout.projectDirectory)
}
