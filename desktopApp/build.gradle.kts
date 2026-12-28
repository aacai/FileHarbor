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
    implementation(project(":workbench-ui"))
    implementation(project(":mysql-jdbc"))
    implementation(project(":postgres-jdbc"))
    implementation(project(":oink"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
    implementation(libs.compose.components.resources)
}

// runPreview 任务：在配置阶段早期设置 preview 属性，
// 使 compose.desktop.application.mainClass 选中 PreviewMainKt
if (gradle.startParameter.taskNames.any { it.endsWith("runPreview") }) {
    project.ext.set("preview", "true")
}

// dmg 的包名与版本；下面自己重打 dmg 壳时要拼出同一个产物路径，所以只写一处
val dmgPackageName = "zhiqiu.app.fileharbor"
val dmgPackageVersion = providers.gradleProperty("fhPackageVersion").getOrElse(libs.versions.appVersion.get())

compose.desktop {
    application {
        mainClass = if (project.findProperty("preview") == "true") {
            "zhiqiu.app.fileharbor.PreviewMainKt"
        } else {
            "zhiqiu.app.fileharbor.MainKt"
        }

        jvmArgs += listOf(
            "-Xmx4096m",
            "-Xms512m",
            // macOS 标题栏反射等需要；保留以避免行为变化
            "--add-opens", "java.desktop/sun.awt=ALL-UNNAMED",
            "--add-opens", "java.desktop/java.awt.peer=ALL-UNNAMED",
            "--add-opens", "java.desktop/sun.lwawt=ALL-UNNAMED",
            "--add-opens", "java.desktop/sun.lwawt.macosx=ALL-UNNAMED",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = dmgPackageName
            packageVersion = dmgPackageVersion
            // dbviewer shares the host's bundled runtime when opened from FileHarbor.
            modules("java.sql", "java.naming", "java.security.jgss", "java.security.sasl",
                "java.management", "java.instrument", "jdk.unsupported")
            macOS { iconFile.set(project.file("src/main/resources/icon.icns")) }
            windows { iconFile.set(project.file("src/main/resources/icon.ico")) }
            linux { iconFile.set(project.file("src/main/resources/icon.png")) }
        }

        // release 任务链自带 ProGuard 裁剪；只 shrink 不改名——插件不输出 mapping，
        // 改名会让线上崩溃栈无法还原。反射/JNI/ServiceLoader 的保留规则见 compose-desktop.pro。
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

// jpackage 的 dmg 往卷根塞背景图、卷图标、.DS_Store 和 .fseventsd，Applications 还是 Finder alias
// 而不是软链，开着「显示隐藏文件」的机器上打开就是一片层叠的文件夹。
// app 镜像已经建好了，最后这层壳自己用 hdiutil 打，卷里只留 app 和 Applications。
fun registerDmgFromAppImage(binaryDirName: String, taskName: String, createTask: String) =
    tasks.register<Exec>(taskName) {
        dependsOn(createTask)

        val appImages = layout.buildDirectory.dir("compose/binaries/$binaryDirName/app").get().asFile
        val staging = layout.buildDirectory.dir("compose/tmp/${binaryDirName}DmgStaging").get().asFile
        val dmg = layout.buildDirectory
            .file("compose/binaries/$binaryDirName/dmg/$dmgPackageName-$dmgPackageVersion.dmg").get().asFile

        inputs.dir(appImages)
        outputs.file(dmg)

        commandLine(
            "sh", "-c",
            """
            set -eu
            rm -rf '$staging' '${dmg.parent}'
            mkdir -p '${dmg.parent}' '${staging.parent}'
            cp -R '${appImages}/.' '$staging/'
            ln -s /Applications '$staging/Applications'
            hdiutil create -volname $dmgPackageName -srcfolder '$staging' -ov -format UDZO -imagekey zlib-level=9 '$dmg'
            """.trimIndent(),
        )
    }

val dmgMain = registerDmgFromAppImage("main", "packageDmgFromAppImage", "createDistributable")
val dmgRelease = registerDmgFromAppImage("main-release", "packageReleaseDmgFromAppImage", "createReleaseDistributable")

tasks.matching { it.name == "packageDmg" || it.name == "packageReleaseDmg" }.configureEach {
    // 不关掉它的话，jpackage 会把上面刚打好的那份盖回去。
    onlyIf { false }
    dependsOn(if (name == "packageDmg") dmgMain else dmgRelease)
}

val rustPackageResources = layout.buildDirectory.dir("rustNative/resources")
val stageRustNativeRelease = tasks.register("stageRustNativeRelease") {
    group = "build"
    description = "Stage Rust JNI libraries (transfer + abc) for desktop release packaging"
}
if (providers.gradleProperty("rustTransfer").map(String::toBoolean).getOrElse(true)) {
    val rustProject = rootProject.layout.projectDirectory.dir("native/transfer")
    val rustBuild = layout.buildDirectory.dir("rustTransfer/cargo")
    val nativeLibraryName = System.mapLibraryName("fileharbor_transfer")
    val buildRustTransferRelease = tasks.register<Exec>("buildRustTransferRelease") {
        workingDir(rustProject)
        inputs.files(rustProject.file("Cargo.toml"), rustProject.file("Cargo.lock"))
        inputs.dir(rustProject.dir("src"))
        outputs.file(rustBuild.map { it.file("release/$nativeLibraryName") })
        commandLine("cargo", "build", "--release", "--locked", "--target-dir", rustBuild.get().asFile.absolutePath)
    }
    val stageOne = tasks.register<Sync>("stageRustTransferRelease") {
        dependsOn(buildRustTransferRelease)
        from(rustBuild.map { it.file("release/$nativeLibraryName") })
        into(rustPackageResources)
    }
    stageRustNativeRelease.configure { dependsOn(stageOne) }
}
// 方舟字节码(.abc)反编译 JNI 库（erek-abc，与鸿蒙端共用核心）。
if (providers.gradleProperty("rustAbc").map(String::toBoolean).getOrElse(true)) {
    val rustProject = rootProject.layout.projectDirectory.dir("native/abc")
    val rustBuild = layout.buildDirectory.dir("rustAbc/cargo")
    val nativeLibraryName = System.mapLibraryName("fileharbor_abc")
    val buildRustAbcRelease = tasks.register<Exec>("buildRustAbcRelease") {
        workingDir(rustProject)
        inputs.files(rustProject.file("Cargo.toml"), rustProject.file("src/lib.rs"))
        inputs.dir(rustProject.dir("src"))
        outputs.file(rustBuild.map { it.file("release/$nativeLibraryName") })
        commandLine("cargo", "build", "--release", "--locked", "--target-dir", rustBuild.get().asFile.absolutePath)
    }
    val stageOne = tasks.register<Sync>("stageRustAbcRelease") {
        dependsOn(buildRustAbcRelease)
        from(rustBuild.map { it.file("release/$nativeLibraryName") })
        into(rustPackageResources)
    }
    stageRustNativeRelease.configure { dependsOn(stageOne) }
}
afterEvaluate {
    tasks.withType<org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask>().configureEach {
        if (name.contains("Release")) {
            dependsOn(stageRustNativeRelease)
            appResourcesDir.set(rustPackageResources)
        }
    }
}
