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

// runPreview 任务：在配置阶段早期设置 preview 属性，
// 使 compose.desktop.application.mainClass 选中 PreviewMainKt
if (gradle.startParameter.taskNames.any { it.endsWith("runPreview") }) {
    project.ext.set("preview", "true")
}

compose.desktop {
    application {
        mainClass = if (project.findProperty("preview") == "true") {
            "zhiqiu.app.fileobservers.PreviewMainKt"
        } else {
            "zhiqiu.app.fileobservers.MainKt"
        }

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

// runPreview 任务：运行 PreviewMain（原生编辑器预览），等同于 run -Ppreview=true
// 用法：./gradlew :desktopApp:runPreview
tasks.register("runPreview") {
    group = "application"
    description = "Runs the preview application (PreviewMain with native editor)"
    dependsOn("run")
}
