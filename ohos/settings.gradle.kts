pluginManagement {
    repositories {
        maven("https://mirrors.tencent.com/nexus/repository/maven-tencent/")
        maven("https://mirrors.tencent.com/nexus/repository/gradle-plugins/")
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://maven.aliyun.com/repository/central")
        gradlePluginPortal()
        google()
        mavenCentral()
    }

    val kotlinVersion = providers.gradleProperty("kuikly.kotlin").get()
    val kspVersion = providers.gradleProperty("kuikly.ksp").get()
    val agpVersion = providers.gradleProperty("kuikly.agp").get()
    resolutionStrategy {
        eachPlugin {
            when (requested.id.id) {
                "org.jetbrains.kotlin.multiplatform",
                "org.jetbrains.kotlin.android",
                "org.jetbrains.kotlin.jvm",
                "org.jetbrains.kotlin.plugin.compose",
                "org.jetbrains.kotlin.plugin.serialization" -> useVersion(kotlinVersion)

                "com.google.devtools.ksp" -> useVersion(kspVersion)

                "com.android.library",
                "com.android.application" -> useVersion(agpVersion)
            }
        }
    }
}

dependencyResolutionManagement {
    repositories {
        maven("https://mirrors.tencent.com/nexus/repository/maven-tencent/")
        maven("https://mirrors.tencent.com/nexus/repository/gradle-plugins/")
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/central")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "fileharbor-ohos"
include(":kuikly-shared")
