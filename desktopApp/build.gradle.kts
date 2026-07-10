import org.gradle.api.tasks.JavaExec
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
    implementation(libs.compose.components.resources)
}
compose.desktop {
    application {
        mainClass = "zhiqiu.app.fileobservers.MainKt"

        jvmArgs += listOf(
            "-Xmx4096m",
            "-Xms512m",
            // KCEF (compose-webview-multiplatform Desktop) 必需的 --add-opens 标志
            "--add-opens", "java.desktop/sun.awt=ALL-UNNAMED",
            "--add-opens", "java.desktop/java.awt.peer=ALL-UNNAMED",
            "--add-opens", "java.desktop/sun.lwawt=ALL-UNNAMED",
            "--add-opens", "java.desktop/sun.lwawt.macosx=ALL-UNNAMED",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "zhiqiu.app.fileobservers"
            packageVersion = "1.0.0"
        }
    }
}

// 调试开关：`./gradlew :desktopApp:run -PdebugJvm=true` 会在 5005 端口开启 JDWP，
// 之后可在 VSCode 中用 "Attach to Desktop (5005)" 配置附加调试。
tasks.matching { it.name == "run" }.configureEach {
    if (project.findProperty("debugJvm") == "true") {
        (this as? JavaExec)?.jvmArgs(
            "-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=5005"
        )
    }
}