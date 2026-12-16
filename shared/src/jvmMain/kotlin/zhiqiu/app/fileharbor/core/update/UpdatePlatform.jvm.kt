package zhiqiu.app.fileharbor.core.update

internal actual fun updatePackageKind(): String {
    val os = System.getProperty("os.name").lowercase()
    val arch = when (System.getProperty("os.arch").lowercase()) {
        "aarch64", "arm64" -> "arm64"
        "amd64", "x86_64" -> "x64"
        else -> "other"
    }
    return when {
        os.contains("mac") -> "mac-$arch"
        os.contains("win") -> "windows-$arch"
        os.contains("linux") -> "linux-$arch"
        else -> "unknown"
    }
}

internal actual fun updateDirectory(): String =
    java.io.File(System.getProperty("user.home"), "Downloads/FileHarbor").absolutePath
