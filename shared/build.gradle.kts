import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

compose.resources {
    publicResClass = true
    packageOfResClass = "fileobserverskm.shared.generated.resources"
    generateResClass = always
}

kotlin {
    jvm()
    
    androidLibrary {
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
            }
        }
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
        }
        androidMain.get().dependsOn(jvmShared)
        jvmMain.dependencies {
            val fxVer = libs.versions.javafx.get()
            implementation("org.openjfx:javafx-web:$fxVer:mac-aarch64")
            implementation("org.openjfx:javafx-media:$fxVer:mac-aarch64")
            implementation("org.openjfx:javafx-swing:$fxVer:mac-aarch64")
            implementation("org.openjfx:javafx-controls:$fxVer:mac-aarch64")
            implementation("org.openjfx:javafx-graphics:$fxVer:mac-aarch64")
            implementation("org.openjfx:javafx-base:$fxVer:mac-aarch64")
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
            implementation(libs.gson)
            implementation(libs.commons.compress)
            implementation(libs.zstd.jni)
            implementation(libs.zip4j)
            implementation(libs.dex2jar)
            implementation(libs.jadx.core)
            implementation(libs.jadx.dex.input)
            implementation(libs.vineflower)
            implementation(libs.baksmali)
            implementation(libs.smali)
            implementation(libs.apk.parser)
            implementation(libs.vico.compose.m3)
            implementation(libs.kermit)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}



dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}