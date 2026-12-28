rootProject.name = "FileHarbor"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        // 官方源优先：阿里云 google 镜像偶发对 plugin marker 返回 502，
        // Gradle 遇 5xx 不会回退后续仓库，会导致 KSP 等插件解析失败；阿里云仅作兜底。
        gradlePluginPortal()
        google()
        mavenCentral()
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
    }
}

dependencyResolutionManagement {
    repositories {
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        google()
        mavenCentral()
        maven("https://jogamp.org/deployment/maven")
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
        // Tree-sitter 运行时与语法包走 Central 直连：阿里云镜像对这些带 .module 元数据的
        // KMP 产物间歇性服务失败，Gradle 会报 "Could not find xxx.aar"（同一文件直连始终 200）。
        exclusiveContent {
            filter {
                includeGroup("io.github.tree-sitter")
                includeGroup("cn.enaium.treesitter")
                includeGroup("com.itsaky.androidide.treesitter")
            }
            forRepository {
                mavenCentral()
            }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":desktopApp")
// Share FileHarbor's okui projects when embedding dbviewer.
for (name in listOf("workbench-core", "workbench-ui", "mysql-jdbc", "postgres-jdbc")) {
    include(":$name")
    project(":$name").projectDir = file("dbviewer/$name")
}
include(":shared")
include(":mcpServer")
include(":headless")
include(":switcher")
include(":codeeditor")
project(":codeeditor").projectDir = file("libs/ComposeCodeEditor")

include(":applewidgets-ui")
project(":applewidgets-ui").projectDir = file("okui/applewidgets-ui")
include(":oink")
project(":oink").projectDir = file("okui/oink")

// 纯 Kotlin 多平台密码学原语（ChaCha20-Poly1305 / Argon2id / SHA 等，零第三方依赖）
include(":crypto-core")
project(":crypto-core").projectDir = file("crypto/crypto-core")

// 纯 Kotlin 多平台签名核心（密钥库管理 + HAP 签名识别/详情，Android/Desktop/鸿蒙共用）
include(":signature-core")
project(":signature-core").projectDir = file("signature/signature-core")

// 纯 Kotlin 多平台下载核心（多线程分块 + m3u8/HLS，Android/Desktop/鸿蒙共用）
include(":download-core")
project(":download-core").projectDir = file("download/download-core")
