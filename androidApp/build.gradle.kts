import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

val signingPropsFile = rootProject.file("androidApp/signing.properties")
val signingProps = Properties()
if (signingPropsFile.exists()) {
    signingPropsFile.inputStream().use { stream ->
        signingProps.load(stream)
    }
}

fun signingProp(name: String, envName: String): String? =
    System.getenv(envName) ?: signingProps.getProperty(name)

val hasSigningConfig = signingProp("storeFile", "KEYSTORE_FILE") != null
        && signingProp("storePassword", "KEYSTORE_PASSWORD") != null
        && signingProp("keyAlias", "KEY_ALIAS") != null
        && signingProp("keyPassword", "KEY_PASSWORD") != null
dependencies {
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)

    implementation(libs.cameraXCore)
    implementation(libs.cameraXCamera2)
    implementation(libs.cameraXLifecycle)
    implementation(libs.cameraXView)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    coreLibraryDesugaring(libs.desugar.jdk.libs)
}

val releaseAbi = "arm64-v8a"

android {
    namespace = "zhiqiu.app.fileharbor"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "zhiqiu.app.fileharbor"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = providers.gradleProperty("appVersionCode").getOrElse(libs.versions.appVersionCode.get()).toInt()
        versionName = providers.gradleProperty("appVersion").getOrElse(libs.versions.appVersion.get())
    }

    // 构建时从 shared/commonMain/resources/editor 复制到 assets/editor
    tasks.register<Copy>("copyEditorAssets") {
        from("${project.rootDir}/shared/src/commonMain/resources/editor")
        into("${project.projectDir}/src/main/assets/editor")
    }
    tasks.named("preBuild").configure {
        dependsOn("copyEditorAssets")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "baksmali.properties"
            excludes += "smali.properties"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE"
            excludes += "/META-INF/LICENSE.txt"
            excludes += "/META-INF/NOTICE"
            excludes += "/META-INF/NOTICE.txt"
            pickFirsts += "META-INF/io.netty.versions.properties"
            pickFirsts += "META-INF/INDEX.LIST"
        }
    }
    signingConfigs {
        // 统一签名：debug 与 release 均使用正式签名（key.jks）
        // 签名信息缺失时（如 CI 未配 Secrets），降级为系统默认 debug 签名，保证构建不中断。
        create("release") {
            if (hasSigningConfig) {
                storeFile = file(signingProp("storeFile", "KEYSTORE_FILE")!!)
                storePassword = signingProp("storePassword", "KEYSTORE_PASSWORD")
                keyAlias = signingProp("keyAlias", "KEY_ALIAS")
                keyPassword = signingProp("keyPassword", "KEY_PASSWORD")
            } else {
                initWith(getByName("debug"))
            }
        }
    }
    buildTypes {
        debug {
            // debug 与 release 统一使用正式签名
            signingConfig = signingConfigs.getByName("release")
        }
        getByName("release") {
            ndk.abiFilters.add(releaseAbi)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "src/main/proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
}
// Build and package the Rust JNI libraries only for Android release variants.
if (providers.gradleProperty("rustTransfer").map(String::toBoolean).getOrElse(true)) {
    val rustProject = rootProject.layout.projectDirectory.dir("native/transfer")
    val rustJniLibraries = layout.buildDirectory.dir("generated/rustTransfer/releaseJniLibs")
    val sdkDirectory = androidComponents.sdkComponents.sdkDirectory
    val minSdkVersion = libs.versions.android.minSdk.get()
    val buildRustTransferRelease = tasks.register<Exec>("buildRustTransferRelease") {
        workingDir(rustProject)
        inputs.files(rustProject.file("Cargo.toml"), rustProject.file("Cargo.lock"))
        inputs.dir(rustProject.dir("src"))
        outputs.dir(rustJniLibraries)
        doFirst { environment("ANDROID_HOME", sdkDirectory.get().asFile.absolutePath) }
        commandLine(
            "cargo", "ndk",
            "-t", releaseAbi,
            "--platform", minSdkVersion, "-o", rustJniLibraries.get().asFile.absolutePath,
            "build", "--release", "--locked",
        )
    }
    android.sourceSets.getByName("release").jniLibs.srcDir(rustJniLibraries.get().asFile)
    tasks.matching { it.name == "mergeReleaseJniLibFolders" }.configureEach {
        dependsOn(buildRustTransferRelease)
    }
}
// 方舟字节码(.abc)反编译 JNI 库（erek-abc，与鸿蒙端共用核心）。
if (providers.gradleProperty("rustAbc").map(String::toBoolean).getOrElse(true)) {
    val rustProject = rootProject.layout.projectDirectory.dir("native/abc")
    val rustJniLibraries = layout.buildDirectory.dir("generated/rustAbc/releaseJniLibs")
    val sdkDirectory = androidComponents.sdkComponents.sdkDirectory
    val minSdkVersion = libs.versions.android.minSdk.get()
    val buildRustAbcRelease = tasks.register<Exec>("buildRustAbcRelease") {
        workingDir(rustProject)
        inputs.files(rustProject.file("Cargo.toml"), rustProject.file("src/lib.rs"))
        inputs.dir(rustProject.dir("src"))
        outputs.dir(rustJniLibraries)
        doFirst { environment("ANDROID_HOME", sdkDirectory.get().asFile.absolutePath) }
        commandLine(
            "cargo", "ndk",
            "-t", releaseAbi,
            "--platform", minSdkVersion, "-o", rustJniLibraries.get().asFile.absolutePath,
            "build", "--release", "--locked",
        )
    }
    android.sourceSets.getByName("release").jniLibs.srcDir(rustJniLibraries.get().asFile)
    tasks.matching { it.name == "mergeReleaseJniLibFolders" }.configureEach {
        dependsOn(buildRustAbcRelease)
    }
}
