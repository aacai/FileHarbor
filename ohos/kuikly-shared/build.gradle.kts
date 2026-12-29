import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    kotlin("plugin.compose")
    id("com.google.devtools.ksp")
}

val kuiklyArtifact = providers.gradleProperty("kuikly.artifact").get()
val coreDirs = providers.gradleProperty("fileharbor.coreDirs").get()
    .split(",")
    .map { it.trim() }
    .filter { it.isNotEmpty() }

// Keep the AndroidX runtime and translate only the renderer imports of shared layouts.
val sharedFileList = rootDir.parentFile.resolve("shared/src/commonMain/kotlin/zhiqiu/app/fileharbor/ui/screen/filelist")
val adaptFileLayout by tasks.registering(Sync::class) {
    from(sharedFileList.resolve("layout"))
    // Share ComposeCodeEditor's pure Kotlin lexer without its Android/JVM rendering layer.
    from(rootDir.parentFile.resolve("libs/ComposeCodeEditor/src/commonMain/kotlin/zhiqiu/codeeditor")) {
        include("EditorLanguage.kt", "highlight/HighlightRules.kt", "highlight/RegexSyntaxHighlighter.kt",
            "highlight/SyntaxHighlighter.kt", "highlight/Token.kt", "render/EditorTheme.kt")
        filter { line: String ->
            line.replace("import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme",
                "import zhiqiu.app.fileharbor.ohos.OhosTheme as OinkTheme")
                .replace("fun isDarkTheme(): Boolean", "internal fun isDarkTheme(): Boolean")
        }
    }
    from(rootDir.parentFile.resolve("okui/oink/src/commonMain/kotlin/zhiqiu/applewidgets/kmp/oink/theme/OinkColors.kt")) {
        filter { line: String -> line.takeUnless { it.startsWith("import zhiqiu.applewidgets.") } }
    }
    into(layout.buildDirectory.dir("generated/fileLayout"))
    filteringCharset = "UTF-8"
    filter { line: String ->
        line.replace("import androidx.compose.foundation.", "import com.tencent.kuikly.compose.foundation.")
            .replace("import androidx.compose.ui.", "import com.tencent.kuikly.compose.ui.")
    }
}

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
            kotlin.srcDir(sharedFileList.resolve("interaction"))
            kotlin.srcDir(sharedFileList.resolve("../../../core/util/ordering"))
            kotlin.srcDir(rootDir.resolve("compat-migration/fileharbor/shared/generated/resources"))
            kotlin.srcDir(rootDir.resolve("compat-migration/org/jetbrains/compose/resources"))
            kotlin.srcDir(adaptFileLayout)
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




