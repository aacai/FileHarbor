import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("com.google.devtools.ksp")
}

val kuiklyArtifact = providers.gradleProperty("kuikly.artifact").get()
val coreDirs = providers.gradleProperty("fileharbor.coreDirs").get()
    .split(",")
    .map { it.trim() }
    .filter { it.isNotEmpty() }

@OptIn(ExperimentalKotlinGradlePluginApi::class)
kotlin {
    ohosArm64 {
        binaries.sharedLib("shared") {
            freeCompilerArgs += "-Xadd-light-debug=enable"
            linkerOpts += "--build-id=sha1"
        }
    }

    sourceSets {
        commonMain {
            // 独立 ohos 构建的 rootDir 是 ohos/，core 源码位于主工程（上级目录）
            kotlin.srcDirs(coreDirs.map { rootDir.parentFile.resolve("$it/src/commonMain/kotlin") })
            // 全量 UI 迁移验证时临时启用下面两行（compat-migration + migrated-src）：
            // kotlin.srcDirs("${projectDir}/../compat-migration")
            // kotlin.srcDirs("${projectDir}/build/migrated-src/kotlin")
            dependencies {
                implementation("com.tencent.kuikly-open:core:$kuiklyArtifact")
                implementation("com.tencent.kuikly-open:core-annotations:$kuiklyArtifact")
                implementation("com.tencent.kuikly-open:compose:$kuiklyArtifact")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.1-KBA-003")
            }
        }
    }
}

dependencies {
    add("kspOhosArm64", "com.tencent.kuikly-open:core-ksp:$kuiklyArtifact")
}

ksp {
    arg("catchException", "false")
}




