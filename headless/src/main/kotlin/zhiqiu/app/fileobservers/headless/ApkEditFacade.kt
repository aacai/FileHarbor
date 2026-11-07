package zhiqiu.app.fileobservers.headless

import java.io.File
import java.util.zip.ZipFile
import net.dongliu.apk.parser.ApkFile
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.core.util.AndroidResourceDecoder
import zhiqiu.app.fileobservers.core.util.ApkDecompileExporter
import zhiqiu.app.fileobservers.core.util.ApkSigner
import zhiqiu.app.fileobservers.core.util.ApkXmlRecompiler
import zhiqiu.app.fileobservers.core.util.ArscBinaryEditor
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.ResourceIdResolver
import zhiqiu.app.fileobservers.data.KeystoreInfo
import zhiqiu.app.fileobservers.data.KeystoreType

/**
 * APK 编辑无 UI 门面：MCP / CLI 只应依赖本类，不要直接碰 Compose ViewModel。
 */
object ApkEditFacade {

    fun info(apkPath: String): Result<String> = runCatching {
        val file = File(apkPath)
        require(file.isFile) { "APK 不存在: $apkPath" }
        ApkFile(file).use { apk ->
            val meta = apk.apkMeta
            val signed = runCatching { ApkSigner.isApkSigned(apkPath) }.getOrDefault(false)
            buildString {
                appendLine("path=$apkPath")
                appendLine("label=${meta.label.orEmpty()}")
                appendLine("packageName=${meta.packageName.orEmpty()}")
                appendLine("versionName=${meta.versionName.orEmpty()}")
                appendLine("versionCode=${meta.versionCode ?: 0}")
                appendLine("minSdk=${meta.minSdkVersion.orEmpty()}")
                appendLine("targetSdk=${meta.targetSdkVersion.orEmpty()}")
                appendLine("signed=$signed")
            }
        }
    }

    fun listEntries(apkPath: String, prefix: String = "", limit: Int = 500): Result<List<String>> =
        runCatching {
            ZipFile(File(apkPath)).use { zip ->
                zip.entries()
                    .asSequence()
                    .filter { !it.isDirectory }
                    .map { it.name }
                    .filter { prefix.isEmpty() || it.startsWith(prefix) }
                    .sorted()
                    .take(limit.coerceIn(1, 5000))
                    .toList()
            }
        }

    fun readXml(apkPath: String, entry: String): Result<String> = runCatching {
        val tmp = File.createTempFile("fo_xml_", ".xml")
        try {
            ZipFile(File(apkPath)).use { zip ->
                val ze = zip.getEntry(entry) ?: error("entry 不存在: $entry")
                zip.getInputStream(ze).use { input -> tmp.outputStream().use { input.copyTo(it) } }
            }
            AndroidResourceDecoder.decodeBinaryXml(tmp, ResourceIdResolver.getResourceTable(apkPath))
        } finally {
            tmp.delete()
        }
    }

    fun writeXml(apkPath: String, entry: String, xmlText: String): Result<Unit> =
        ApkXmlRecompiler.recompile(apkPath, entry, xmlText)

    fun sign(
        inputApk: String,
        outputApk: String,
        keystorePath: String? = null,
        alias: String? = null,
        storePassword: String? = null,
        keyPassword: String? = null,
        keystoreName: String = "mcp-keystore",
    ): Result<Unit> = runCatching {
        val info =
            if (keystorePath.isNullOrBlank()) {
                null
            } else {
                require(!alias.isNullOrBlank()) { "指定 keystore 时需要 alias" }
                require(!storePassword.isNullOrBlank()) { "指定 keystore 时需要 store_password" }
                KeystoreInfo(
                    id = "mcp-${keystorePath.hashCode().toUInt()}",
                    name = keystoreName,
                    filePath = keystorePath,
                    alias = alias,
                    storePassword = storePassword,
                    keyPassword = keyPassword ?: storePassword,
                    type = KeystoreType.JKS,
                )
            }
        ApkSigner.signApk(
            inputApk = inputApk,
            outputApk = outputApk,
            keystoreInfo = info,
            v1SigningEnabled = false,
            v2SigningEnabled = true,
            v3SigningEnabled = true,
        )
    }

    fun decompileExport(apkPath: String, outDir: String, appName: String? = null): Result<String> =
        runCatching {
            val result =
                ApkDecompileExporter.export(
                    apkPath = apkPath,
                    appName = appName ?: File(apkPath).nameWithoutExtension,
                    baseDir = outDir,
                )
            if (!result.success) error(result.message.ifBlank { "导出失败" })
            "root=${result.rootDir}\njavaDir=${result.javaDir}\njavaFiles=${result.javaFiles}\nresourceFiles=${result.resourceFiles}"
        }

    fun listDexClasses(dexPath: String, query: String = "", limit: Int = 500): Result<List<String>> =
        runCatching {
            val file = File(dexPath)
            require(file.isFile) { "DEX 不存在: $dexPath" }
            val classes = DexParser.parse(listOf(file)) { }
            classes
                .asSequence()
                .map { it.name.removePrefix("L").removeSuffix(";").replace('/', '.') }
                .filter { query.isBlank() || it.contains(query, ignoreCase = true) }
                .sorted()
                .take(limit.coerceIn(1, 5000))
                .toList()
        }

    fun readSmali(dexPath: String, className: String): Result<String> = runCatching {
        DexParser.extractSmaliCode(File(dexPath), className)
    }

    fun writeSmali(dexPath: String, className: String, smali: String): Result<Unit> = runCatching {
        val dex = File(dexPath)
        require(dex.isFile) { "DEX 不存在: $dexPath" }
        DexParser.beginDexEdit(dex)
        try {
            DexParser.saveSmaliToDex(dex, className, smali)
        } finally {
            DexParser.clearDexEditContext(dex.absolutePath)
        }
    }

    /**
     * 修改 APK 内某个 dex entry 的 smali：抽出 → 改 → 写回 APK → testkey 重签。
     */
    fun writeSmaliInApk(
        apkPath: String,
        dexEntry: String,
        className: String,
        smali: String,
    ): Result<Unit> = runCatching {
        val apk = File(apkPath)
        require(apk.isFile) { "APK 不存在: $apkPath" }
        val tmpDex = File.createTempFile("fo_dex_", ".dex")
        try {
            ArchiveManager.extractSingleEntry(apk, dexEntry, tmpDex)
            DexParser.beginDexEdit(tmpDex)
            try {
                DexParser.saveSmaliToDex(tmpDex, className, smali)
            } finally {
                DexParser.clearDexEditContext(tmpDex.absolutePath)
            }
            val out = File(apk.parent, "${apk.nameWithoutExtension}_dexedit.apk")
            ArchiveManager.replaceDexInApk(apk, out, mapOf(dexEntry to tmpDex))
            ApkSigner.signApk(
                inputApk = out.absolutePath,
                outputApk = apk.absolutePath,
                keystoreInfo = null,
                v1SigningEnabled = false,
                v2SigningEnabled = true,
                v3SigningEnabled = true,
            )
            out.delete()
        } finally {
            tmpDex.delete()
        }
    }

    fun arscSetValue(
        arscPath: String,
        resourceId: Int,
        originalValue: String,
        newValue: String,
    ): Result<Unit> =
        ArscBinaryEditor.applyEdits(
            arscPath,
            listOf(
                ArscBinaryEditor.Edit(
                    resourceId = resourceId,
                    originalValue = originalValue,
                    newValue = newValue,
                ),
            ),
        )

    fun decodeArscDump(arscPath: String): Result<String> = runCatching {
        val file = File(arscPath)
        require(file.isFile) { "ARSC 不存在: $arscPath" }
        AndroidResourceDecoder.decodeArsc(file)
    }
}
