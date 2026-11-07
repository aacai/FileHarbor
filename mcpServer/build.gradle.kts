plugins {
    alias(libs.plugins.kotlinJvm)
    application
}

dependencies {
    // 只依赖 headless 门面，不直接碰 UI / Compose 代码路径
    implementation(projects.headless)
    implementation(libs.kotlin.mcp.sdk.server)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.io.core)
}

application {
    mainClass.set("zhiqiu.app.fileobservers.mcp.MainKt")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}
