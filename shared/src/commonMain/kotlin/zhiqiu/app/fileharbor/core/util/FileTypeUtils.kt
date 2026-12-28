package zhiqiu.app.fileharbor.core.util

import java.io.File

/** 平台安装包类型：Android 走应用内安装，其余一律交给系统打开。 */
enum class InstallerKind {
    ANDROID, IPA, WINDOWS, MACOS, LINUX,
}

/**
 * 文件类型检测工具
 * 集中管理所有文件类型相关的检测逻辑
 */
object FileTypeUtils {

    /**
     * 常见压缩包 / 容器扩展名（小写，不含点）。
     * 包括但不限于 zip、7z、apk、apks、xapk 及各类打包格式。
     */
    private val ARCHIVE_EXTENSIONS = setOf(
        "zip", "7z", "rar", "tar",
        "gz", "bz2", "xz", "lzma", "lz4", "zst",
        "tgz", "tbz2", "txz",
        "apk", "apks", "xapk", "aab", "hap", "hsp",
        "jar", "aar", "war", "ear",
        "dmg", "iso", "cab", "arj", "deb", "rpm", "cpio", "wim", "pkg",
    )

    /** 复合后缀，如 `archive.tar.gz` */
    private val COMPOUND_ARCHIVE_SUFFIXES = listOf(
        "tar.gz", "tar.bz2", "tar.xz", "tar.zst", "tar.lzma",
    )

    /** 可在应用内预览目录结构（含 apk/jar，供长按菜单「预览压缩包」） */
    private val PREVIEWABLE_EXTENSIONS = setOf("zip", "7z", "apk", "hap", "hsp", "jar", "aar", "tar", "iso")

    /** 单击直接进入目录浏览的压缩包（不含 apk/jar/aar 等特殊容器） */
    private val CLICK_ARCHIVE_PREVIEW_EXTENSIONS = setOf("zip", "7z", "tar", "iso")

    /** zip4j 可追加写入的 zip 系容器 */
    private val ZIP_WRITABLE_EXTENSIONS = setOf(
        "zip", "apk", "apks", "xapk", "hap", "hsp", "jar", "aar", "war", "ear",
    )

    /**
     * 平台安装包扩展名 → 类型。`.aab` 是构建产物（需 bundletool），不算可直接处理的安装包，故不在此列。
     * `.dmg/.deb/.rpm/.pkg` 同时属于 ARCHIVE_EXTENSIONS：长按仍可「预览压缩包」，单击走安装包入口。
     */
    private val INSTALLER_EXTENSIONS = mapOf(
        "apk" to InstallerKind.ANDROID,
        "apks" to InstallerKind.ANDROID,
        "xapk" to InstallerKind.ANDROID,
        "ipa" to InstallerKind.IPA,
        "exe" to InstallerKind.WINDOWS,
        "msi" to InstallerKind.WINDOWS,
        "msix" to InstallerKind.WINDOWS,
        "appx" to InstallerKind.WINDOWS,
        "dmg" to InstallerKind.MACOS,
        "pkg" to InstallerKind.MACOS,
        "app" to InstallerKind.MACOS,
        "deb" to InstallerKind.LINUX,
        "rpm" to InstallerKind.LINUX,
        "appimage" to InstallerKind.LINUX,
    )

    /** 识别平台安装包；非安装包返回 null。 */
    fun getInstallerKind(name: String): InstallerKind? =
        INSTALLER_EXTENSIONS[name.substringAfterLast('.', "").lowercase()]

    fun getInstallerKind(file: File): InstallerKind? =
        if (file.isFile) getInstallerKind(file.name) else null

    fun isInstallerFile(name: String): Boolean = getInstallerKind(name) != null

    /** 数字分卷：`.001` … `.999` */
    private val NUMERIC_SPLIT_EXT = Regex("""^\d{3}$""")

    /** zip 分卷：`.z01` / `.z02` … */
    private val ZIP_SPLIT_EXT = Regex("""^z\d{2,}$""", RegexOption.IGNORE_CASE)

    /** rar 分卷：`.r00` / `.r01` … */
    private val RAR_SPLIT_EXT = Regex("""^r\d{2}$""", RegexOption.IGNORE_CASE)

    /**
     * 判断文件名是否表示压缩包（含分卷、复合后缀、Android 打包格式等）。
     */
    fun isArchiveFile(name: String): Boolean {
        val lower = name.lowercase().trim()
        if (lower.isEmpty()) return false

        COMPOUND_ARCHIVE_SUFFIXES.forEach { suffix ->
            if (lower.endsWith(".$suffix")) return true
        }

        if (lower.endsWith(".rar") && ".part" in lower) return true

        val lastDot = lower.lastIndexOf('.')
        if (lastDot > 0) {
            val lastExt = lower.substring(lastDot + 1)
            if (NUMERIC_SPLIT_EXT.matches(lastExt) || lastExt.matches(ZIP_SPLIT_EXT) || lastExt.matches(RAR_SPLIT_EXT)) {
                val baseName = lower.substring(0, lastDot)
                if (baseName.endsWith(".tar") || hasArchiveExtension(baseName) || isArchiveFile(baseName)) {
                    return true
                }
            }
        }

        return hasArchiveExtension(lower)
    }

    fun isArchiveFile(file: File): Boolean = file.isFile && isArchiveFile(file.name)

    /** 是否为分卷压缩包的分片文件 */
    fun isSplitArchivePart(name: String): Boolean {
        val lower = name.lowercase()
        val lastDot = lower.lastIndexOf('.')
        if (lastDot <= 0) return false
        val lastExt = lower.substring(lastDot + 1)
        if (!NUMERIC_SPLIT_EXT.matches(lastExt) && !lastExt.matches(ZIP_SPLIT_EXT) && !lastExt.matches(RAR_SPLIT_EXT)) {
            return false
        }
        val baseName = lower.substring(0, lastDot)
        return isArchiveFile(baseName) || hasArchiveExtension(baseName) || baseName.endsWith(".tar")
    }

    /** 是否可在应用内预览目录结构（zip / 7z / tar.gz / 分卷首片等） */
    fun isPreviewableArchive(name: String): Boolean {
        val lower = name.lowercase().trim()
        if (lower.isEmpty()) return false
        if (PREVIEWABLE_EXTENSIONS.any { ext -> lower.endsWith(".$ext") }) return true
        if (COMPOUND_ARCHIVE_SUFFIXES.any { suffix -> lower.endsWith(".$suffix") }) return true
        if (isSplitArchivePart(name)) return true
        return false
    }

    fun isPreviewableArchive(file: File): Boolean = file.isFile && isPreviewableArchive(file.name)

    /**
     * 单击文件时是否应作为压缩包目录打开。
     * apk / jar / aar 等虽可预览，但单击走各自专有逻辑（如 APK 信息页）。
     */
    fun opensArchiveDirectoryOnClick(name: String): Boolean {
        val lower = name.lowercase().trim()
        if (lower.isEmpty()) return false
        if (CLICK_ARCHIVE_PREVIEW_EXTENSIONS.any { ext -> lower.endsWith(".$ext") }) return true
        if (COMPOUND_ARCHIVE_SUFFIXES.any { suffix -> lower.endsWith(".$suffix") }) return true
        if (isSplitArchivePart(name)) return true
        return false
    }

    fun opensArchiveDirectoryOnClick(file: File): Boolean =
        file.isFile && opensArchiveDirectoryOnClick(file.name)

    fun isApkFile(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".apk") ||
            lower.endsWith(".aab") ||
            lower.endsWith(".apks") ||
            lower.endsWith(".xapk")
    }

    fun isApkFile(file: File): Boolean = file.isFile && isApkFile(file.name)

    /** 鸿蒙应用包（HAP / HSP），与 APK 共用签名详情与签名管理流程。 */
    fun isHapFile(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".hap") || lower.endsWith(".hsp")
    }

    fun isHapFile(file: File): Boolean = file.isFile && isHapFile(file.name)

    /** 可直接安装到设备的包文件：普通 APK、拆分/增量包 .apks、APKPure 容器 .xapk（不含不能直接安装的 .aab）。 */
    fun isInstallableApk(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".apk") || lower.endsWith(".apks") || lower.endsWith(".xapk")
    }

    /** 是否可通过 zip4j 追加写入（zip 系容器，含 apk / apks / xapk） */
    fun isZipWritableArchive(name: String): Boolean {
        val lower = name.lowercase()
        return ZIP_WRITABLE_EXTENSIONS.any { ext -> lower.endsWith(".$ext") }
    }

    fun isZipWritableArchive(file: File): Boolean = file.isFile && isZipWritableArchive(file.name)

    private fun hasArchiveExtension(name: String): Boolean {
        val ext = name.substringAfterLast('.', "")
        return ext in ARCHIVE_EXTENSIONS
    }

    /**
     * 检查文件是否为 DEX 文件
     */
    fun isDexFile(name: String): Boolean = name.lowercase().endsWith(".dex")

    /**
     * 检查文件是否为 XML 文件
     */
    fun isXmlFile(name: String): Boolean = name.lowercase().endsWith(".xml")

    /**
     * 检查文件是否为 ARSC 文件
     */
    fun isArscFile(name: String): Boolean = name.lowercase().endsWith(".arsc")

    /** 检查文件是否为鸿蒙方舟字节码（ArkCompiler Bytecode）文件。 */
    fun isAbcFile(name: String): Boolean = name.lowercase().endsWith(".abc")

    /**
     * 检查文件是否为 JKS/Keystore 文件
     */
    fun isJksFile(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".jks") || lower.endsWith(".keystore") || lower.endsWith(".bks")
    }

    /**
     * 检查文件是否为 PK8 文件
     */
    fun isPk8File(name: String): Boolean = name.lowercase().endsWith(".pk8")

    /**
     * 检查文件是否为 SO 库文件
     */
    fun isSoFile(name: String): Boolean = name.lowercase().endsWith(".so")

    /**
     * 检查文件是否为图片文件
     */
    fun isImageFile(mimeType: String, name: String): Boolean {
        if (mimeType.startsWith("image/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "ico", "svg")
    }

    /**
     * 检查文件是否为音频文件
     */
    fun isAudioFile(mimeType: String, name: String): Boolean {
        if (mimeType.startsWith("audio/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp3", "wav", "ogg", "flac", "aac", "wma", "m4a")
    }

    /**
     * 检查文件是否为视频文件
     */
    fun isVideoFile(mimeType: String, name: String): Boolean {
        if (mimeType.startsWith("video/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp4", "avi", "mkv", "mov", "wmv", "flv", "webm", "m4v", "3gp")
    }

    /**
     * 根据文件扩展名猜测 MIME 类型
     */
    fun guessMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "txt" -> "text/plain"
            "json" -> "application/json"
            "xml", "plist" -> "application/xml"
            "html" -> "text/html"
            "apk" -> "application/vnd.android.package-archive"
            "hap", "hsp" -> "application/vnd.harmonyos.hap"
            "abc" -> "application/vnd.harmonyos.abc"
            else -> "application/octet-stream"
        }
    }
}
