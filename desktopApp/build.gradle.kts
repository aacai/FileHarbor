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
}

compose.desktop {
    application {
        mainClass = "zhiqiu.app.fileobservers.MainKt"

        jvmArgs += listOf(
            "-Xmx1024m",
            "--add-opens", "javafx.media/com.sun.media.jfxmedia.events=ALL-UNNAMED",
            "--add-opens", "javafx.media/com.sun.media.jfxmedia=ALL-UNNAMED",
            "--add-opens", "javafx.web/com.sun.webkit=ALL-UNNAMED",
            "--add-opens", "javafx.web/javafx.scene.web=ALL-UNNAMED",
            "--add-exports", "javafx.base/com.sun.javafx=ALL-UNNAMED",
            "--add-exports", "javafx.web/com.sun.webkit=ALL-UNNAMED",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "zhiqiu.app.fileobservers"
            packageVersion = "1.0.0"
        }
    }
}