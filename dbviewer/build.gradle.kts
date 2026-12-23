plugins {
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

// The host can compile the same source trees concurrently.
subprojects {
    layout.buildDirectory.set(rootProject.layout.buildDirectory.dir(name))
}
