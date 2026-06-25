import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(projects.shared)

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
    implementation(compose.material3)
    implementation(libs.compose.webview.multiplatform.desktop)
    implementation("dev.datlag:kcef:2025.03.23")
}

compose.desktop {
    application {
        mainClass = "zhiqiu.app.fileobservers.MainKt"

        jvmArgs += listOf(
            "-Xmx4096m",
            "-Xms512m",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "zhiqiu.app.fileobservers"
            packageVersion = "1.0.0"
        }
    }
}