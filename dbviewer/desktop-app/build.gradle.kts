plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}
dependencies {
    implementation(project(":workbench-ui"))
    implementation(project(":mysql-jdbc"))
    implementation(project(":oink"))
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(compose.desktop.currentOs)
}
compose.desktop {
    application { mainClass = "zhiqiu.dbviewer.MainKt" }
}
