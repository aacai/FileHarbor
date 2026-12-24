pluginManagement {
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/central")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/central")
        google()
        mavenCentral()
    }
}
rootProject.name = "dbviewer"
include(":workbench-core", ":workbench-ui", ":mysql-jdbc", ":postgres-jdbc", ":desktop-app")
val okui = file(providers.gradleProperty("okuiDir").getOrElse("vendor/okui"))
require(okui.resolve("oink/build.gradle.kts").exists()) { "Set -PokuiDir=<okui checkout>. See README.md" }
for (name in listOf("applewidgets-ui", "oink")) {
    include(":$name")
    project(":$name").projectDir = okui.resolve(name)
}
