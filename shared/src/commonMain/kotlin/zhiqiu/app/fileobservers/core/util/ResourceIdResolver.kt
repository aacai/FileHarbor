package zhiqiu.app.fileobservers.core.util

import net.dongliu.apk.parser.parser.ResourceTableParser
import net.dongliu.apk.parser.struct.resource.ResourceTable
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile

data class ResourceInfo(
    val typeName: String,
    val entryName: String,
    val value: String,
    val resourceId: Int
) {
    val hexId: String get() = "0x${Integer.toHexString(resourceId)}"

    val qualifiedName: String get() = "R.$typeName.$entryName"
}

object ResourceIdResolver {

    private val cache = ConcurrentHashMap<String, Map<Int, ResourceInfo>>()
    private val tableCache = ConcurrentHashMap<String, ResourceTable>()

    /**
     * 从 APK (zip) 中提取并解析 resources.arsc，构建 resourceId → ResourceInfo 的映射。
     * 结果按 APK 路径缓存。
     */
    fun resolveFromApk(apkPath: String): Map<Int, ResourceInfo> {
        return cache.getOrPut(apkPath) {
            runCatching { parseApkResources(apkPath) }.getOrDefault(emptyMap())
        }
    }

    fun getResourceTable(apkPath: String): ResourceTable? {
        if (tableCache.containsKey(apkPath)) return tableCache[apkPath]
        runCatching { parseApkResourceTable(apkPath) }
        return tableCache[apkPath]
    }

    fun lookup(apkPath: String, resourceId: Int): ResourceInfo? {
        return resolveFromApk(apkPath)[resourceId]
    }

    fun lookupHex(apkPath: String, hexString: String): ResourceInfo? {
        val id = runCatching {
            java.lang.Long.decode(hexString).toInt()
        }.getOrNull() ?: return null
        return lookup(apkPath, id)
    }

    /**
     * 在已解析的资源中搜索（按名称、值、十六进制 ID 模糊匹配）。
     */
    fun search(apkPath: String, query: String, limit: Int = 100): List<ResourceInfo> {
        if (query.isBlank()) return emptyList()
        val map = resolveFromApk(apkPath)
        val q = query.lowercase()
        return map.values
            .filter { info ->
                info.entryName.lowercase().contains(q) ||
                    info.value.lowercase().contains(q) ||
                    info.hexId.lowercase().contains(q) ||
                    info.typeName.lowercase().contains(q)
            }
            .take(limit)
    }

    fun clearCache() {
        cache.clear()
        tableCache.clear()
    }

    /**
     * 将资源 ID 字面量（0x 十六进制或纯十进制）解析为 Int。
     * 供 [JavaResourceAnnotator] 与 [SmaliResourceAnnotator] 共用，避免重复实现。
     */
    fun parseResourceIdLiteral(literal: String): Int? = runCatching {
        when {
            literal.startsWith("0x", ignoreCase = true) -> java.lang.Long.decode(literal).toInt()
            else -> literal.toLong().toInt()
        }
    }.getOrNull()

    private fun parseApkResourceTable(apkPath: String) {
        val arscBytes = extractArscFromZip(apkPath) ?: return
        val buffer = ByteBuffer.wrap(arscBytes).order(ByteOrder.LITTLE_ENDIAN)
        val parser = ResourceTableParser(buffer)
        parser.parse()
        tableCache[apkPath] = parser.resourceTable
    }

    private fun parseApkResources(apkPath: String): Map<Int, ResourceInfo> {
        val arscBytes = extractArscFromZip(apkPath) ?: return emptyMap()
        val buffer = ByteBuffer.wrap(arscBytes).order(ByteOrder.LITTLE_ENDIAN)
        val parser = ResourceTableParser(buffer)
        parser.parse()
        val resourceTable = parser.resourceTable
        tableCache[apkPath] = resourceTable
        return buildResourceMap(resourceTable)
    }

    private fun extractArscFromZip(apkPath: String): ByteArray? {
        val file = File(apkPath)
        if (!file.exists()) return null
        return runCatching {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry("resources.arsc") ?: return@use null
                zip.getInputStream(entry).use { it.readBytes() }
            }
        }.getOrNull()
    }

    fun buildResourceMapFromTable(resourceTable: ResourceTable): Map<Int, ResourceInfo> =
        buildResourceMap(resourceTable)

    /**
     * 根据 @type/name 反查资源 ID。
     * @return resourceId，找不到返回 null
     */
    fun findResourceIdByName(apkPath: String, typeName: String, entryName: String): Int? {
        val map = resolveFromApk(apkPath)
        return map.values.firstOrNull { it.typeName == typeName && it.entryName == entryName }?.resourceId
    }

    private fun buildResourceMap(resourceTable: ResourceTable): Map<Int, ResourceInfo> {
        val result = mutableMapOf<Int, ResourceInfo>()
        for (pkgId in listOf(127, 1, 2, 3, 126, 125)) {
            val pkg = runCatching { resourceTable.getPackage(pkgId.toShort()) }.getOrNull() ?: continue
            for ((typeId, typeSpec) in pkg.typeSpecMap) {
                val typeName = typeSpec.name ?: "type_$typeId"
                val types = pkg.getTypes(typeId) ?: continue
                if (types.isEmpty()) continue
                val type = types[0]
                val offsets = type.offsets
                for (i in offsets.indices) {
                    if (offsets[i] == -1L) continue
                    val entry = type.getResourceEntry(i) ?: continue
                    val entryName = entry.key ?: "entry_$i"
                    val resId = (pkgId shl 24) or (typeId.toInt() shl 16) or i
                    val valueStr = runCatching {
                        entry.toStringValue(resourceTable, Locale.getDefault())
                    }.getOrNull() ?: ""
                    result[resId] = ResourceInfo(
                        typeName = typeName,
                        entryName = entryName,
                        value = valueStr,
                        resourceId = resId
                    )
                }
            }
        }
        return result
    }

    // --- Dex path → APK path registry ---

    private val dexToApkMap = ConcurrentHashMap<String, String>()

    fun registerDexApkMapping(dexDir: String, apkPath: String) {
        dexToApkMap[dexDir] = apkPath
    }

    /**
     * 从 dex 文件路径推断 APK 路径。
     * 先查已注册的映射，然后按目录层级往上搜索。
     */
    fun findApkForDex(dexPath: String): String? {
        val dexFile = File(dexPath)
        val dir = if (dexFile.isDirectory) dexFile.absolutePath else dexFile.parent ?: return null
        dexToApkMap[dir]?.let { return it }
        for ((registeredDir, apk) in dexToApkMap) {
            if (dir.startsWith(registeredDir)) return apk
        }
        return findApkInParentDirs(File(dir))?.absolutePath
    }

    private fun findApkInParentDirs(dir: File?): File? {
        var current = dir
        while (current != null && current.exists()) {
            val apkFiles = current.listFiles { _, name -> name.lowercase().endsWith(".apk") }
            if (!apkFiles.isNullOrEmpty()) return apkFiles[0]
            current = current.parentFile
        }
        return null
    }
}
