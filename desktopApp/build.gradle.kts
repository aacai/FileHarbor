import org.gradle.api.tasks.JavaExec
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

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

        // release 任务链自带 ProGuard 裁剪；只 shrink 不改名——插件不输出 mapping，
        // 改名会让线上崩溃栈无法还原。反射/JNI/ServiceLoader 的保留规则见 compose-desktop.pro。
        // optimize 也必须关：JCEF 远程模式的 thrift 桩在 classpath 上没有父类，
        // 优化期的字节码求值会抛 IncompleteClassHierarchyException 直接中止 ProGuard。
        buildTypes.release.proguard {
            optimize.set(false)
            configurationFiles.from(project.file("compose-desktop.pro"))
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

// ProGuard 重写了 class 字节码，签名 jar（这里是 BouncyCastle 三个）里 META-INF/*.SF 的摘要
// 就和实际类文件对不上了，JVM 一加载被改过的类就抛 SecurityException: SHA-256 digest error，
// TLS 自签证书直接生成不出来。裁剪产物本来就不是原始制品，把签名摘掉才是对的。
val minifiedJarsDir = layout.buildDirectory.dir("compose/tmp/main-release/proguard")
tasks.matching { it.name == "proguardReleaseJars" }.configureEach {
    val jarsDir = minifiedJarsDir
    doLast {
        val signatureEntry = Regex("META-INF/[^/]+\\.(SF|DSA|RSA|EC)")
        val jars = jarsDir.get().asFile.listFiles()?.filter { f ->
            f.isFile && f.name.endsWith(".jar")
        }.orEmpty()
        for (jar in jars) {
            val signed = ZipFile(jar).use { zip ->
                zip.entries().asSequence().any { entry -> signatureEntry.matches(entry.name) }
            }
            if (!signed) continue

            val tmp = File(jar.parentFile, jar.name + ".unsigned")
            ZipFile(jar).use { zip ->
                tmp.outputStream().buffered().use { fileOut ->
                    ZipOutputStream(fileOut).use { out ->
                        zip.entries().asSequence()
                            .filterNot { entry -> signatureEntry.matches(entry.name) }
                            .forEach { entry ->
                                out.putNextEntry(ZipEntry(entry.name))
                                zip.getInputStream(entry).use { it.copyTo(out) }
                                out.closeEntry()
                            }
                    }
                }
            }
            check(jar.delete() && tmp.renameTo(jar)) { "摘除 jar 签名失败: ${jar.path}" }
            println("[proguard] 已摘除签名：${jar.name}")
        }
    }
}
