package zhiqiu.app.fileharbor.core.util

import androidx.compose.ui.graphics.ImageBitmap
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

data class HapAppInfo(
    val appName: String? = null,
    val packageName: String? = null,
    val versionName: String? = null,
    val versionCode: Long? = null,
    val icon: ImageBitmap? = null,
)

/**
 * 读取 HAP/HSP 包内图标与基础信息。
 *
 * 安全约束：
 * - 必须先通过 [InstallerFormatVerifier] 内容校验，绝不凭 .hap 扩展名直接解析；
 * - 全程只读 ZIP 条目、不落盘解压（无 Zip Slip），单条目读取设上限（防 zip bomb）；
 * - 容忍任意畸形内容，任何异常都返回 null，不向调用方抛出。
 */
fun extractHapAppInfo(hapPath: String): HapAppInfo? {
    if (InstallerFormatVerifier.detect(hapPath) != InstallerFormat.HAP) return null
    return runCatching {
        ZipFile(File(hapPath)).use { zip ->
            if (zip.size() > MAX_ENTRIES) return null
            val names = ArrayList<String>(zip.size())
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val name = entries.nextElement().name
                if (name.length <= MAX_NAME_LEN) names.add(name)
                if (names.size > MAX_ENTRIES) return null
            }

            val config = readConfig(zip, names)
            val iconName = config.iconMediaName
            val iconBytes = findIconBytes(zip, names, iconName)
            val icon = iconBytes?.let { decodeApkIconBytes(it) }
            val label = config.labelStringName?.let { resolveStringResource(zip, names, it) }
            HapAppInfo(
                appName = label?.takeIf { it.isNotBlank() },
                packageName = config.bundleName?.takeIf { it.isNotBlank() },
                versionName = config.versionName?.takeIf { it.isNotBlank() },
                versionCode = config.versionCode,
                icon = icon,
            )
        }
    }.getOrNull()
}

fun extractHapIcon(hapPath: String): ImageBitmap? = extractHapAppInfo(hapPath)?.icon

private data class HapConfig(
    val iconMediaName: String? = null,
    val labelStringName: String? = null,
    val bundleName: String? = null,
    val versionName: String? = null,
    val versionCode: Long? = null,
)

private fun readConfig(zip: ZipFile, names: List<String>): HapConfig {
    // Stage 模型：AppScope/app.json5（应用级，优先级最高）+ module.json5（入口 Ability）
    // FA 模型：config.json
    val appJson = readFirstText(
        zip,
        "AppScope/app.json5", "AppScope/app.json", "app.json5", "app.json",
    )
    val moduleJson = readFirstText(zip, "module.json5", "module.json")
    val configJson = readText(zip, "config.json")
    val combined = listOfNotNull(appJson, moduleJson, configJson).joinToString("\n")

    val iconMedia = extractPattern(combined, """"icon"\s*:\s*"\${'$'}media:([A-Za-z0-9_]+)"""")
    val labelString = extractPattern(combined, """"label"\s*:\s*"\${'$'}string:([A-Za-z0-9_]+)"""")
    val bundleName = extractPattern(combined, """"bundleName"\s*:\s*"([^"]+)"\s*[,}\n]""")
    val versionName = extractPattern(combined, """"versionName"\s*:\s*"([^"]+)"\s*[,}\n]""")
    val versionCode = extractPattern(combined, """"versionCode"\s*:\s*(\d+)""")?.toLongOrNull()
    return HapConfig(iconMedia, labelString, bundleName, versionName, versionCode)
}

private fun resolveStringResource(zip: ZipFile, names: List<String>, stringName: String): String? {
    val candidateNames = names.filter { it.contains("/element/") && it.endsWith("string.json") }
    for (entryName in candidateNames) {
        val text = readText(zip, entryName) ?: continue
        val regex = Regex("""\{[^{}]*"name"\s*:\s*"${Regex.escape(stringName)}"[^{}]*"value"\s*:\s*"([^"]*)"[^{}]*\}""")
        regex.find(text)?.groupValues?.get(1)?.let { return it }
    }
    return null
}

private fun findIconBytes(zip: ZipFile, names: List<String>, iconMediaName: String?): ByteArray? {
    val iconCandidates = names.filter { isMediaImage(it) }
    if (iconCandidates.isEmpty()) return null

    // 优先按 $media:<name> 精确匹配文件名（不含扩展名），base 目录优先
    if (iconMediaName != null) {
        val mediaStem = iconMediaName.substringAfterLast(':')
        val exact = iconCandidates
            .filter { it.substringAfterLast('/').substringBeforeLast('.') == mediaStem }
            .sortedWith(compareBy<String> { if (it.contains("/base/")) 0 else 1 }.thenBy { it.length })
        exact.firstNotNullOfOrNull { readRaster(zip, it) }?.let { return it }
    }

    // 回退：常见图标命名 + base 目录优先 + 取最大光栅图
    val byPriority = iconCandidates.sortedWith(
        compareByDescending<String> { iconHintScore(it) }
            .thenBy { if (it.contains("/base/")) 0 else 1 }
            .thenByDescending { it.length }
    )
    return byPriority.firstNotNullOfOrNull { readRaster(zip, it) }
}

private fun iconHintScore(name: String): Int {
    val stem = name.substringAfterLast('/').substringBeforeLast('.').lowercase()
    return when {
        stem == "app_icon" || stem == "starticon" || stem == "icon" -> 3
        stem.contains("icon") -> 2
        stem.contains("foreground") -> 1
        else -> 0
    }
}

private fun isMediaImage(name: String): Boolean {
    val lower = name.lowercase()
    return lower.contains("/media/") &&
        (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp"))
}

private fun readRaster(zip: ZipFile, name: String): ByteArray? =
    InstallerFormatVerifier.readEntry(zip, name, MAX_ICON_BYTES)?.takeIf { isRasterImageBytes(it) }

private fun readText(zip: ZipFile, name: String): String? =
    InstallerFormatVerifier.readEntry(zip, name, MAX_CONFIG_BYTES)?.toString(Charsets.UTF_8)

private fun readFirstText(zip: ZipFile, vararg names: String): String? =
    names.firstNotNullOfOrNull { readText(zip, it) }

private fun extractPattern(text: String, pattern: String): String? =
    Regex(pattern).find(text)?.groupValues?.get(1)

private const val MAX_ENTRIES = 20000
private const val MAX_NAME_LEN = 512
private const val MAX_CONFIG_BYTES = 1024 * 1024
private const val MAX_ICON_BYTES = 8 * 1024 * 1024
