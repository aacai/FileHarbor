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
        implementation(project(":postgres-jdbc"))
        implementation(libs.kotlin.test)
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.kotlinx.coroutines.get()}")
        implementation("org.jetbrains.compose.ui:ui-test:${libs.versions.composeMultiplatform.get()}")
        implementation(compose.desktop.currentOs)
    }
}

tasks.withType<Test>().configureEach {
    if (System.getenv("DBVIEWER_PG_TEST_PASSWORD") != null) outputs.upToDateWhen { false }
}
