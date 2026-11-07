plugins {
    alias(libs.plugins.kotlinJvm)
}

dependencies {
    // MCP / CLI 入口只依赖本模块。APK 能力暂时仍经 shared 提供，
    // 对外只暴露 ApkEditFacade / FileWorkspaceFacade，避免工具层直接碰 UI。
    api(projects.shared)
    implementation(libs.apk.parser)
    implementation(libs.kotlinx.coroutines.core)
}
