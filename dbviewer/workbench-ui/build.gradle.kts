plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}
kotlin {
    jvm()
    sourceSets.commonMain.dependencies {
        api(project(":workbench-core"))
        implementation(project(":oink"))
        implementation(libs.compose.foundation)
        implementation(libs.compose.materialIconsExtended)
        implementation(libs.compose.runtime)
    }
    sourceSets.jvmTest.dependencies {
        implementation(libs.kotlin.test)
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.kotlinx.coroutines.get()}")
        implementation("org.jetbrains.compose.ui:ui-test:${libs.versions.composeMultiplatform.get()}")
        implementation(compose.desktop.currentOs)
    }
}
