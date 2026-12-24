import java.nio.file.Files

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}
dependencies {
    implementation(project(":workbench-ui"))
    implementation(project(":mysql-jdbc"))
    implementation(project(":postgres-jdbc"))
    implementation(project(":oink"))
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(compose.desktop.currentOs)
}
compose.desktop {
    application {
        mainClass = "zhiqiu.dbviewer.MainKt"
        nativeDistributions {
            // Dependencies of the JDBC drivers and native credential integration.
            modules("java.sql", "java.naming", "java.security.jgss", "java.security.sasl",
                "java.management", "java.instrument", "jdk.unsupported")
        }
    }
}

// The window can outlive a rebuild. Give each run its own copy of the classpath.
tasks.withType<JavaExec>().configureEach {
    if (name != "run") return@configureEach
    doFirst {
        val snapshot = Files.createTempDirectory("dbviewer-run-").toFile()
        val privateClasspath = classpath.files.filter { it.exists() }.mapIndexed { index, source ->
            val target = snapshot.resolve(index.toString()).resolve(source.name)
            if (source.isDirectory) source.copyRecursively(target) else source.copyTo(target)
            target
        }
        classpath = files(privateClasspath)
    }
    doLast {
        classpath.files.firstOrNull()?.parentFile?.parentFile
            ?.takeIf { it.name.startsWith("dbviewer-run-") }?.deleteRecursively()
    }
}
