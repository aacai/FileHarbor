package zhiqiu.app.fileharbor.core.util

import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.util.Log
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.getApplicationContext
import java.io.File

/**
 * Android 回退列举（实现细节，common 只认 [tryFallbackListDirectory]）：
 * 1. Shizuku shell `ls`
 * 2. su `ls`
 * 3. 对不可列目录做名探测 / StorageManager 合成
 *    （`/`、`/storage…`、`/data`、`/data/user`、`/data/data`）
 *
 * 说明：完整浏览 `/data` 内容需要 Root（KernelSU/Magisk 给本应用授权，
 * 或 Shizuku 以 root 启动）。无 Root 时至少能展示常见子目录入口与本应用私有目录。
 */
actual fun tryFallbackListDirectory(path: String): List<FileInfo>? =
    AndroidFallbackFs.listDirectory(path)

actual fun listFileSystemRoots(): List<FileInfo> = emptyList()

actual fun describePermissionProblem(path: String): String? = "ANDROID"

actual fun rootLaunchCommand(): String? = null

actual fun requestPrivilegedAccess() {
    ShizukuApkInstaller.init()
    ShizukuApkInstaller.requestPermissionIfNeeded()
}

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

    /** `/data` 下常见目录（不可 list 时 exists 探测，与 MT 无 Root 时看到的结构类似）。 */
    private val WELL_KNOWN_DATA_NAMES =
        listOf(
            "adb", "anr", "app", "app-asec", "app-lib", "app-private", "backup",
            "cache", "dalvik-cache", "data", "data_mirror", "fonts", "gsid",
            "local", "lost+found", "media", "mediadrm", "misc", "misc_ce", "misc_de",
            "nativetest", "nativetest64", "nfc", "odm_data", "property", "rollback",
            "ssh", "system", "system_ce", "system_de", "user", "user_de",
            "vendor", "vendor_ce", "vendor_de",
        )

    fun listDirectory(path: String): List<FileInfo>? {
        val names = listNames(path) ?: return null
        val parent = File(path)
        // 合成探测层：父不可读时 isDirectory 常为假，仍按目录展示
        val forceDir = isSyntheticProbeParent(path)
        return names.map { name -> toFileInfo(parent, name, forceDirectory = forceDir) }
    }

    private fun listNames(path: String): List<String>? {
        // /data 系更依赖特权：有 Binder 就先要一次授权，避免一直只靠探测
        if (needsPrivilegeHint(path)) {
            ShizukuApkInstaller.requestPermissionIfNeeded()
        }
        listNamesViaShizuku(path)?.let { return it }
        listNamesViaSu(path)?.let { return it }
        listNamesViaProbe(path)?.let { return it }
        ShizukuApkInstaller.requestPermissionIfNeeded()
        return null
    }

    private fun needsPrivilegeHint(path: String): Boolean {
        val n = path.trimEnd('/').ifEmpty { "/" }
        return n == "/data" || n.startsWith("/data/")
    }

    private fun isSyntheticProbeParent(path: String): Boolean {
        val n = path.trimEnd('/').ifEmpty { "/" }
        return n == "/storage" || n == "/storage/emulated" || n == "/storage/self" ||
            n == "/data" || n == "/data/user" || n == "/data/user_de" ||
            n == "/data/data" || n.matches(Regex("""/data/user(?:_de)?/\d+"""))
    }

    /**
     * 父目录不可列时的名探测 / 合成：
     * - `/`：已知根项 exists 探测
     * - `/storage`：固定 emulated/self + StorageManager 卷
     * - `/storage/emulated`：用户 0 等
     * - `/storage/self`：primary
     * - `/data`：已知子目录 exists 探测
     * - `/data/user`、`/data/user_de`：用户 id
     * - `/data/data`、`/data/user/0`：至少本应用包名（无 Root 看不到其它应用）
     */
    private fun listNamesViaProbe(path: String): List<String>? {
        val normalized = path.trimEnd('/').ifEmpty { "/" }
        return when {
            normalized == "/" -> probeRoot()
            normalized == "/storage" -> probeStorage()
            normalized == "/storage/emulated" -> probeStorageEmulated()
            normalized == "/storage/self" -> listOf("primary")
            normalized == "/data" -> probeData()
            normalized == "/data/user" || normalized == "/data/user_de" -> probeDataUsers(normalized)
            normalized == "/data/data" ||
                normalized.matches(Regex("""/data/user(?:_de)?/\d+""")) ->
                probeAppDataDir(normalized)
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

    private fun probeData(): List<String>? {
        val found =
            WELL_KNOWN_DATA_NAMES.filter { name ->
                val f = File("/data", name)
                runCatching { f.exists() || f.isDirectory || f.isFile }.getOrDefault(false)
            }
        Log.i(TAG, "data probe found=${found.size}")
        return found.takeIf { it.isNotEmpty() }
    }

    private fun probeDataUsers(parent: String): List<String>? {
        val names = linkedSetOf("0")
        for (id in (0..20) + listOf(999)) {
            val f = File(parent, id.toString())
            if (runCatching { f.exists() || f.isDirectory }.getOrDefault(false)) {
                names += id.toString()
            }
        }
        return names.toList()
    }

    /** 无 Root 时其它应用 data 目录 exists 为 false；至少展示本应用，便于进入。 */
    private fun probeAppDataDir(parent: String): List<String>? {
        val ctx = getApplicationContext()
        val names = linkedSetOf<String>()
        ctx?.packageName?.let { pkg ->
            val f = File(parent, pkg)
            if (runCatching { f.exists() || f.isDirectory }.getOrDefault(false)) {
                names += pkg
            } else {
                // 本应用目录通常一定存在
                names += pkg
            }
        }
        Log.i(TAG, "app-data probe parent=$parent names=$names")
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
            hiddenKind = FileUtils.hiddenKindOf(child),
        )
    }

    private fun listNamesViaShizuku(path: String): List<String>? {
        // 无授权时静默跳过；/data 等会在 listNames 开头主动要权
        if (!ShizukuApkInstaller.hasPermission()) return null
        val quoted = shellSingleQuote(path)
        val attempts =
            listOf(
                arrayOf("ls", "-1A", "--", path),
                arrayOf("ls", "-1A", path),
                arrayOf("sh", "-c", "ls -1A -- $quoted"),
                arrayOf("sh", "-c", "ls -1A $quoted"),
            )
        for (cmd in attempts) {
            val out =
                runCatching { ShizukuApkInstaller.execCapture(cmd) }
                    .onFailure { Log.w(TAG, "Shizuku ls failed path=$path cmd=${cmd.joinToString()}", it) }
                    .getOrNull()
                    ?: continue
            parseLsNames(out)?.let {
                Log.i(TAG, "Shizuku ls ok path=$path count=${it.size}")
                return it
            }
        }
        return null
    }

    private fun listNamesViaSu(path: String): List<String>? {
        // KernelSU / Magisk / APatch：su 可能只对已授权应用可见
        val suBins =
            arrayOf(
                "su",
                "/system/bin/su",
                "/system/xbin/su",
                "/sbin/su",
                "/debug_ramdisk/su",
                "/data/adb/ksu/bin/su",
                "/data/adb/magisk/busybox",
            )
        val quoted = shellSingleQuote(path)
        val scripts =
            arrayOf(
                "ls -1A -- $quoted",
                "ls -1A $quoted",
            )
        for (su in suBins) {
            for (script in scripts) {
                val out =
                    runCatching {
                        val args =
                            if (su.endsWith("busybox")) {
                                arrayOf(su, "sh", "-c", script)
                            } else {
                                arrayOf(su, "-c", script)
                            }
                        val pb =
                            ProcessBuilder(*args)
                                .redirectErrorStream(true)
                                .start()
                        val text = pb.inputStream.bufferedReader().readText()
                        val code = pb.waitFor()
                        if (code != 0) {
                            Log.w(TAG, "su ls exit=$code bin=$su path=$path out=${text.take(200)}")
                            return@runCatching null
                        }
                        text
                    }.getOrNull()
                if (out != null) {
                    parseLsNames(out)?.let { return it }
                }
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
