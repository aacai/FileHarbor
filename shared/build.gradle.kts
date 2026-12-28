import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                // 纯 KMP 密码学原语：凭据加密用 ChaCha20-Poly1305
                implementation(projects.cryptoCore)
                // 纯 KMP 签名核心：密钥库统一管理与 HAP 签名识别
                api(projects.signatureCore)
                // 纯 KMP 下载核心：多线程分块 + m3u8/HLS 调度
                api(projects.downloadCore)
            }
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "fileharbor.shared.generated.resources"
    generateResClass = always
}

kotlin {
    jvm()

    android {
       namespace = "zhiqiu.app.fileharbor.shared"
       compileSdk {
           version = release(libs.versions.android.compileSdk.get().toInt()) {
               minorApiLevel = 1
           }
       }
       minSdk = libs.versions.android.minSdk.get().toInt()

       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
    }

    sourceSets {
        val jvmShared by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.apksig)
                implementation(libs.ktor.server.cio)
                implementation(libs.ktor.server.core)
                implementation(libs.ktor.server.websockets)
                implementation(libs.ktor.server.content.negotiation)
                implementation(libs.ktor.serialization.kotlinx.json)
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.bouncycastle.prov)
                implementation(libs.bouncycastle.pkix)
            }
        }
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.documentfile)
            implementation(libs.cameraXCore)
            implementation(libs.cameraXCamera2)
            implementation(libs.cameraXLifecycle)
            implementation(libs.cameraXView)
            implementation(libs.shizuku.api)
            implementation(libs.shizuku.provider)
        }
        androidMain.get().dependsOn(jvmShared)
        jvmMain.dependencies {
            implementation(libs.jcodec)
            implementation("javazoom:jlayer:1.0.1")
            implementation(libs.bouncycastle.prov)
            implementation(libs.bouncycastle.pkix)
            // Windows 原生标题栏着色（DWM），与 macOS 的 installMacCustomTitleBar 对称
            implementation(libs.jna)
            // 远端 DB 管理：sqlx4k 只放在 JVM，Android 侧走 expect/actual 占位
            implementation(libs.sqlx4k.postgres)
            implementation(libs.sqlx4k.mysql)
        }
        jvmMain.get().dependsOn(jvmShared)
        commonMain.dependencies {
            api(project(":codeeditor"))
            api(project(":switcher"))
            implementation(project(":oink"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.materialIconsExtended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.androidx.collection)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.coil3.compose)
            implementation(libs.coil3.network.ktor)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.backdrop)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.commons.compress)
            implementation(libs.zstd.jni)
            implementation(libs.tukaani.xz)
            implementation(libs.zip4j)
            implementation(libs.dex2jar)
            implementation(libs.jadx.core)
            implementation(libs.jadx.dex.input)
            implementation(libs.baksmali)
            implementation(libs.smali)
            implementation(libs.apk.parser)
            implementation(libs.vico.compose)
            implementation(libs.kermit)
            implementation(libs.minaFtpd)
            implementation(libs.commonsNet)
            implementation(libs.sshdCore)
            implementation(libs.sshdSftp)
            implementation(libs.zxingCore)
            implementation(libs.room3.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.multiplatformMarkdownRenderer)
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
            implementation(libs.ktor.server.websockets)
            implementation(libs.ktor.server.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.cio)
            implementation(libs.ktor.client.content.negotiation)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
            implementation(libs.compose.ui.test)
        }
        // Compose 桌面 UI 测试（jvmTest）需要 Skiko 原生运行时来加载 .dylib/.so，
        // 该原生库不会随 ui-test 自动进入 jvmTest 运行时类路径，需按当前 OS/架构显式补上。
        // 仅当存在对应原生 artifact 时才添加，避免其它平台解析失败。
        val skikoRuntime: String? =
            when {
                System.getProperty("os.name").contains("Mac", ignoreCase = true) &&
                    System.getProperty("os.arch").contains("aarch64") ->
                    "org.jetbrains.skiko:skiko-awt-runtime-macos-arm64:0.144.6"
                System.getProperty("os.name").contains("Mac", ignoreCase = true) &&
                    !System.getProperty("os.arch").contains("aarch64") ->
                    "org.jetbrains.skiko:skiko-awt-runtime-macos-x64:0.144.6"
                System.getProperty("os.name").contains("Linux", ignoreCase = true) ->
                    "org.jetbrains.skiko:skiko-awt-runtime-linux-x64:0.144.6"
                System.getProperty("os.name").contains("Windows", ignoreCase = true) ->
                    "org.jetbrains.skiko:skiko-awt-runtime-windows-x64:0.144.6"
                else -> null
            }
        if (skikoRuntime != null) {
            jvmTest.dependencies {
                implementation(skikoRuntime)
            }
        }
    }
}



dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
    add("kspCommonMainMetadata", libs.room3.compiler)
    add("kspAndroid", libs.room3.compiler)
    add("kspJvm", libs.room3.compiler)
}

tasks.withType<ProcessResources> {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

// Fix KSP task execution order
tasks.configureEach {
    when (name) {
        "kspKotlinJvm", "kspAndroidMain" -> {
            mustRunAfter("kspCommonMainKotlinMetadata")
        }
    }
}

// Keep the version shown by the update checker in sync with both app packages.
val generateAppVersion by tasks.registering {
    val version = providers.gradleProperty("appVersion").getOrElse(libs.versions.appVersion.get())
    val output = layout.buildDirectory.dir("generated/appVersion/commonMain")
    inputs.property("version", version)
    outputs.dir(output)
    doLast {
        val file = output.get().file("zhiqiu/app/fileharbor/AppVersion.kt").asFile
        file.parentFile.mkdirs()
        file.writeText("package zhiqiu.app.fileharbor\n\nconst val APP_VERSION = \"$version\"\n")
    }
}
kotlin.sourceSets.commonMain.get().kotlin.srcDir(generateAppVersion)
