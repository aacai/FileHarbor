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
            kotlin.srcDir("build/generated/ksp/metadata/commonMain/kotlin")
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "fileobserverskm.shared.generated.resources"
    generateResClass = always
}

kotlin {
    jvm()
    
    android {
       namespace = "zhiqiu.app.fileobservers.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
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
                implementation(libs.ktor.server.netty)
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
            implementation(libs.cameraXCore)
            implementation(libs.cameraXCamera2)
            implementation(libs.cameraXLifecycle)
            implementation(libs.cameraXView)
        }
        androidMain.get().dependsOn(jvmShared)
        jvmMain.dependencies {
            implementation(libs.jcodec)
            implementation("javazoom:jlayer:1.0.1")
            implementation(libs.ktor.server.netty)
            implementation(libs.bouncycastle.prov)
            implementation(libs.bouncycastle.pkix)
        }
        jvmMain.get().dependsOn(jvmShared)
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.materialIconsExtended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.coil3.compose)
            implementation(libs.coil3.network.ktor)
            implementation(libs.voyager.navigator)
            implementation(libs.voyager.transitions)
            implementation(libs.voyager.screenmodel)
            implementation(libs.gson)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.commons.compress)
            implementation(libs.zstd.jni)
            implementation(libs.zip4j)
            implementation(libs.dex2jar)
            implementation(libs.jadx.core)
            implementation(libs.jadx.dex.input)
            implementation(libs.baksmali)
            implementation(libs.smali)
            implementation(libs.apk.parser)
            implementation(libs.vico.compose.m3)
            implementation(libs.kermit)
            api(libs.compose.webview.multiplatform)
            implementation(libs.minaFtpd)
            implementation(libs.commonsNet)
            implementation(libs.sshdCore)
            implementation(libs.sshdSftp)
            implementation(libs.zxingCore)
            implementation(libs.room3.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.multiplatformMarkdownRenderer)
            implementation(libs.multiplatformMarkdownRendererM3)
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
        }
    }
}



dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
    add("kspCommonMainMetadata", libs.room3.compiler)
    add("kspAndroid", libs.room3.compiler)
    add("kspJvm", libs.room3.compiler)
}