package zhiqiu.app.fileobservers.core.util

import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.util.Log
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.getApplicationContext
import java.io.File

/**
 * Android 回退列举（实现细节，common 只认 [tryFallbackListDirectory]）：
 * 1. Shizuku shell `ls`
 * 2. su `ls`
 * 3. 对不可列目录做名探测 / StorageManager 合成（`/`、`/storage`、`/storage/emulated`、`/storage/self`）
 */
actual fun tryFallbackListDirectory(path: String): List<FileInfo>? =
    AndroidFallbackFs.listDirectory(path)

internal object AndroidFallbackFs {
    private const val TAG = "FallbackFs"

    /**
     * AOSP / 常见 OEM 根目录名。无法 list `/` 时逐个 [File.exists] 探测，
     * 效果接近 MT 在无 Root 时也能看到的那批入口。
     */
    private val WELL_KNOWN_ROOT_NAMES =
        listOf(
            "acct", "apex", "bin", "bugreports", "cache", "config", "cust",
            "d", "data", "data_mirror", "debug_ramdisk", "dev", "etc",
            "init", "linkerconfig", "metadata", "mi_ext", "mnt",
            "odm", "odm_dlkm", "oem", "opconfig", "opcust", "postinstall",
            "proc", "product", "sdcard", "second_stage_resources", "storage",
            "sys", "system", "system_dlkm", "system_ext", "vendor", "vendor_dlkm",
        )

    fun listDirectory(path: String): List<FileInfo>? {
        val names = listNames(path) ?: return null
        val parent = File(path)
        // 仅合成探测的这几层：父不可读时 isDirectory 常为假，仍按目录展示
        val forceDir = isSyntheticStorageParent(path)
        return names.map { name -> toFileInfo(parent, name, forceDirectory = forceDir) }
    }

    private fun listNames(path: String): List<String>? {
        listNamesViaShizuku(path)?.let { return it }
        listNamesViaSu(path)?.let { return it }
        listNamesViaProbe(path)?.let { return it }
        // 下次刷新有机会：弹出 Shizuku 授权
        ShizukuApkInstaller.requestPermissionIfNeeded()
        return null
    }

    private fun isSyntheticStorageParent(path: String): Boolean {
        val n = path.trimEnd('/').ifEmpty { "/" }
        return n == "/storage" || n == "/storage/emulated" || n == "/storage/self"
    }

    /**
     * 父目录不可列时的名探测 / 合成：
     * - `/`：已知根项 exists 探测
     * - `/storage`：固定 emulated/self + StorageManager 卷
     * - `/storage/emulated`：用户 0 等（父不可列但 /0 往往可进）
     * - `/storage/self`：primary
     */
    private fun listNamesViaProbe(path: String): List<String>? {
        val normalized = path.trimEnd('/').ifEmpty { "/" }
        return when (normalized) {
            "/" -> probeRoot()
            "/storage" -> probeStorage()
            "/storage/emulated" -> probeStorageEmulated()
            "/storage/self" -> listOf("primary")
            else -> null
        }
    }

    private fun probeRoot(): List<String>? {
        val found =
            WELL_KNOWN_ROOT_NAMES.filter { name ->
                val f = File("/", name)
                runCatching { f.exists() || f.isFile || f.isDirectory }.getOrDefault(false)
            }
        Log.i(TAG, "root probe found=${found.size}")
        return found.takeIf { it.isNotEmpty() }
    }

    /** MT 在 /storage 至少展示 emulated、self；再合并已挂载卷首段名。 */
    private fun probeStorage(): List<String>? {
        val names = linkedSetOf("emulated", "self")
        for (volPath in storageVolumePaths()) {
            val rel = volPath.removePrefix("/storage/").trim('/')
            val first = rel.substringBefore('/')
            if (first.isNotEmpty()) names += first
        }
        // 可 exists 的也并入（部分机型有 usb / 卡槽节点）
        for (name in names.toList()) {
            val f = File("/storage", name)
            if (!runCatching { f.exists() || f.isDirectory }.getOrDefault(false)) {
                // 仍保留：emulated/self 在 SELinux 下 exists 常为 false，但必须展示
            }
        }
        Log.i(TAG, "storage probe names=$names")
        return names.toList().takeIf { it.isNotEmpty() }
    }

    private fun probeStorageEmulated(): List<String>? {
        val names = linkedSetOf<String>()
        // 主用户 + Environment 路径
        runCatching {
            Environment.getExternalStorageDirectory()?.absolutePath
                ?.removePrefix("/storage/emulated/")
                ?.substringBefore('/')
                ?.takeIf { it.isNotEmpty() }
                ?.let { names += it }
        }
        names += "0"
        for (volPath in storageVolumePaths()) {
            if (!volPath.startsWith("/storage/emulated/")) continue
            val id = volPath.removePrefix("/storage/emulated/").substringBefore('/')
            if (id.isNotEmpty()) names += id
        }
        // 多用户 / 应用分身常见 id
        for (id in (0..20) + listOf(999)) {
            val f = File("/storage/emulated/$id")
            if (runCatching { f.exists() || f.canRead() || f.isDirectory }.getOrDefault(false)) {
                names += id.toString()
            }
        }
        Log.i(TAG, "emulated probe names=$names")
        return names.toList().takeIf { it.isNotEmpty() }
    }

    private fun storageVolumePaths(): List<String> {
        val ctx = getApplicationContext() ?: return emptyList()
        return runCatching {
            val sm = ctx.getSystemService(StorageManager::class.java) ?: return emptyList()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                sm.storageVolumes.mapNotNull { it.directory?.absolutePath }
            } else {
                @Suppress("DEPRECATION")
                sm.storageVolumes.mapNotNull { vol ->
                    runCatching {
                        val m = vol.javaClass.getMethod("getPathFile")
                        (m.invoke(vol) as? File)?.absolutePath
                    }.getOrNull()
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun toFileInfo(parent: File, name: String, forceDirectory: Boolean = false): FileInfo {
        val cleanName = name.trimEnd('/')
        val child = File(parent, cleanName)
        val isDir =
            forceDirectory ||
                runCatching { child.isDirectory }.getOrDefault(false) ||
                name.endsWith("/")
        return FileInfo(
            name = cleanName,
            path = child.absolutePath,
            size = if (isDir) 0L else runCatching { child.length() }.getOrDefault(0L),
            lastModified = runCatching { child.lastModified() }.getOrDefault(0L),
            isDirectory = isDir,
            mimeType = if (isDir) "inode/directory" else FileUtils.resolveMimeType(child),
        )
    }

    private fun listNamesViaShizuku(path: String): List<String>? {
        // 无授权时静默跳过；授权弹窗放到全部回退失败后再请求，避免每次打开 `/` 都打扰
        if (!ShizukuApkInstaller.hasPermission()) return null
        val out =
            runCatching {
                ShizukuApkInstaller.execCapture(arrayOf("ls", "-1A", "--", path))
            }.onFailure { Log.w(TAG, "Shizuku ls failed path=$path", it) }
                .getOrNull()
                ?: return null
        return parseLsNames(out)
    }

    private fun listNamesViaSu(path: String): List<String>? {
        val suBins =
            arrayOf(
                "su",
                "/system/bin/su",
                "/system/xbin/su",
                "/sbin/su",
                "/debug_ramdisk/su",
            )
        for (su in suBins) {
            val out =
                runCatching {
                    val pb =
                        ProcessBuilder(su, "-c", "ls -1A -- ${shellSingleQuote(path)}")
                            .redirectErrorStream(true)
                            .start()
                    val text = pb.inputStream.bufferedReader().readText()
                    val code = pb.waitFor()
                    if (code != 0) {
                        Log.w(TAG, "su ls exit=$code path=$path out=${text.take(200)}")
                        return@runCatching null
                    }
                    text
                }.getOrNull()
            if (out != null) {
                parseLsNames(out)?.let { return it }
            }
        }
        return null
    }

    private fun parseLsNames(stdout: String): List<String>? {
        val names =
            stdout
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "." && it != ".." }
                .filterNot { it.startsWith("ls:") || it.contains("Permission denied", ignoreCase = true) }
                .toList()
        return names.takeIf { it.isNotEmpty() }
    }

    private fun shellSingleQuote(s: String): String =
        "'" + s.replace("'", "'\\''") + "'"
}
