package zhiqiu.app.fileobservers.ui.screen.about

/**
 * 本应用所引用/使用的第三方开源项目。点击条目可跳转到对应的开源主页。
 */
data class OpenSourceProject(
    val name: String,
    val author: String,
    val license: String,
    val url: String
)

val openSourceProjects: List<OpenSourceProject> = listOf(
    OpenSourceProject("Kotlin", "JetBrains", "Apache-2.0", "https://github.com/JetBrains/kotlin"),
    OpenSourceProject(
        name = "Compose Multiplatform",
        author = "JetBrains",
        license = "Apache-2.0",
        url = "https://github.com/JetBrains/compose-multiplatform"
    ),
    OpenSourceProject(
        name = "kotlinx.serialization",
        author = "Kotlin Team",
        license = "Apache-2.0",
        url = "https://github.com/Kotlin/kotlinx.serialization"
    ),
    OpenSourceProject(
        name = "Ktor",
        author = "Ktor",
        license = "Apache-2.0",
        url = "https://github.com/ktorio/ktor"
    ),
    OpenSourceProject(
        name = "Navigation Compose",
        author = "AndroidX / JetBrains",
        license = "Apache-2.0",
        url = "https://developer.android.com/jetpack/androidx/releases/navigation"
    ),
    OpenSourceProject(
        name = "Coil",
        author = "Coil",
        license = "Apache-2.0",
        url = "https://github.com/coil-kt/coil"
    ),
    OpenSourceProject(
        name = "AndroidX",
        author = "Google",
        license = "Apache-2.0",
        url = "https://github.com/androidx/androidx"
    ),
    OpenSourceProject(
        name = "Room",
        author = "Google",
        license = "Apache-2.0",
        url = "https://github.com/androidx/androidx/tree/main/room"
    ),
    OpenSourceProject(
        name = "Apache Commons Compress",
        author = "Apache",
        license = "Apache-2.0",
        url = "https://github.com/apache/commons-compress"
    ),
    OpenSourceProject(
        name = "zstd-jni",
        author = "Luben Karavelov",
        license = "BSD-3-Clause",
        url = "https://github.com/luben/zstd-jni"
    ),
    OpenSourceProject(
        name = "XZ for Java",
        author = "Tukaani Project",
        license = "Public Domain",
        url = "https://github.com/tukaani-project/xz"
    ),
    OpenSourceProject(
        name = "Zip4j",
        author = "Srikanth Reddy Lingala",
        license = "Apache-2.0",
        url = "https://github.com/srikanth-lingala/zip4j"
    ),
    OpenSourceProject(
        name = "JADX (Java Decompiler)",
        author = "Skylot",
        license = "Apache-2.0",
        url = "https://github.com/skylot/jadx"
    ),
    OpenSourceProject(
        name = "dex2jar",
        author = "DexPatcher",
        license = "Apache-2.0",
        url = "https://github.com/DexPatcher/dex2jar"
    ),
    OpenSourceProject(
        name = "smali / baksmali",
        author = "Google",
        license = "Apache-2.0",
        url = "https://github.com/google/smali"
    ),
    OpenSourceProject(
        name = "apksig",
        author = "Google",
        license = "Apache-2.0",
        url = "https://android.googlesource.com/platform/tools/apksig"
    ),
    OpenSourceProject(
        name = "apk-parser",
        author = "Dong Liu",
        license = "Apache-2.0",
        url = "https://github.com/dongliu/apk-parser"
    ),
    OpenSourceProject(
        name = "Vico",
        author = "Patryk Andrzejewski",
        license = "Apache-2.0",
        url = "https://github.com/patrykandpatrick/vico"
    ),
    OpenSourceProject(
        name = "Kermit",
        author = "Touchlab",
        license = "Apache-2.0",
        url = "https://github.com/touchlab/Kermit"
    ),
    OpenSourceProject(
        name = "Compose WebView Multiplatform",
        author = "KevinnZou",
        license = "Apache-2.0",
        url = "https://github.com/KevinnZou/compose-webview-multiplatform"
    ),
    OpenSourceProject(
        name = "multiplatform-markdown-renderer",
        author = "Mike Penz",
        license = "Apache-2.0",
        url = "https://github.com/mikepenz/multiplatform-markdown-renderer"
    ),
    OpenSourceProject(
        name = "Apache MINA FTP Server",
        author = "Apache",
        license = "Apache-2.0",
        url = "https://github.com/apache/mina-ftpserver"
    ),
    OpenSourceProject(
        name = "Apache Commons Net",
        author = "Apache",
        license = "Apache-2.0",
        url = "https://github.com/apache/commons-net"
    ),
    OpenSourceProject(
        name = "Apache MINA SSHD",
        author = "Apache",
        license = "Apache-2.0",
        url = "https://github.com/apache/mina-sshd"
    ),
    OpenSourceProject(
        name = "Bouncy Castle",
        author = "Legion of the Bouncy Castle",
        license = "MIT",
        url = "https://github.com/bcgit/bc-java"
    ),
    OpenSourceProject(
        name = "ZXing",
        author = "Zxing",
        license = "Apache-2.0",
        url = "https://github.com/zxing/zxing"
    ),
    OpenSourceProject(
        name = "JCodec",
        author = "JCodec",
        license = "BSD-2-Clause",
        url = "https://github.com/jcodec/jcodec"
    )
)
