package zhiqiu.app.fileobservers.core.util

import android.content.pm.PackageManager
import android.util.Log
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.File
import java.io.InputStream

/**
 * 借助 Shizuku（adb/root 特权）安装 APK：
 * - Binder 可用且未授权时主动 [Shizuku.requestPermission]
 * - 已授权则用 `pm install-create / install-write / install-commit` 会话安装（可写应用私有路径的 APK）
 * - 不可用时返回 false，由调用方回退系统安装器
 */
internal object ShizukuApkInstaller {
    private const val TAG = "ShizukuApkInstaller"
    private const val PERMISSION_REQUEST_CODE = 0x464F // 'FO'

    @Volatile
    private var permissionListenerRegistered = false

    fun init() {
        if (permissionListenerRegistered) return
        permissionListenerRegistered = true
        runCatching {
            Shizuku.addRequestPermissionResultListener { requestCode, grantResult ->
                if (requestCode == PERMISSION_REQUEST_CODE) {
                    Log.i(TAG, "permission result=${grantResult == PackageManager.PERMISSION_GRANTED}")
                }
            }
        }
    }

    fun isBinderAlive(): Boolean =
        runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasPermission(): Boolean =
        isBinderAlive() &&
            runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }
                .getOrDefault(false)

    /** Binder 活着但未授权时弹出 Shizuku 授权框；已授权或无服务则静默返回。 */
    fun requestPermissionIfNeeded() {
        if (!isBinderAlive()) return
        if (hasPermission()) return
        runCatching { Shizuku.requestPermission(PERMISSION_REQUEST_CODE) }
            .onFailure { Log.w(TAG, "requestPermission failed", it) }
    }

    /**
     * 尝试用 Shizuku 安装。未就绪时会尝试要权限并返回 false（本次回退系统安装）。
     */
    fun tryInstall(apkFiles: List<File>): Boolean {
        if (apkFiles.isEmpty() || apkFiles.any { !it.exists() || !it.isFile }) return false
        init()
        if (!isBinderAlive()) return false
        if (!hasPermission()) {
            requestPermissionIfNeeded()
            return false
        }
        return runCatching { installWithPmSession(apkFiles) }
            .onFailure { Log.w(TAG, "Shizuku install failed", it) }
            .getOrDefault(false)
    }

    private fun installWithPmSession(apkFiles: List<File>): Boolean {
        val createOut = execCapture(arrayOf("pm", "install-create", "-r", "-t", "--user", "current"))
        val sessionId =
            Regex("""\[(\d+)]""")
                .find(createOut)
                ?.groupValues
                ?.getOrNull(1)
                ?: run {
                    Log.w(TAG, "install-create failed: $createOut")
                    return false
                }
        try {
            apkFiles.forEachIndexed { index, apk ->
                val splitName =
                    if (apkFiles.size == 1) {
                        "base.apk"
                    } else {
                        apk.name.ifBlank { "split_$index.apk" }
                    }
                val writeCode =
                    execWithStdin(
                        cmd =
                            arrayOf(
                                "pm",
                                "install-write",
                                "-S",
                                apk.length().toString(),
                                sessionId,
                                splitName,
                            ),
                        stdin = apk.inputStream(),
                    )
                if (writeCode != 0) {
                    Log.w(TAG, "install-write failed code=$writeCode split=$splitName")
                    execCapture(arrayOf("pm", "install-abandon", sessionId))
                    return false
                }
            }
            val commitOut = execCapture(arrayOf("pm", "install-commit", sessionId))
            val ok = commitOut.contains("Success", ignoreCase = true)
            if (!ok) {
                Log.w(TAG, "install-commit failed: $commitOut")
            }
            return ok
        } catch (t: Throwable) {
            runCatching { execCapture(arrayOf("pm", "install-abandon", sessionId)) }
            throw t
        }
    }

    private fun shizukuService(): IShizukuService {
        val binder = Shizuku.getBinder() ?: error("Shizuku binder null")
        return IShizukuService.Stub.asInterface(binder)
            ?: error("IShizukuService asInterface null")
    }

    private fun newProcess(cmd: Array<String>): java.lang.Process {
        @Suppress("DEPRECATION")
        val raw = shizukuService().newProcess(cmd, null, null)
            ?: error("newProcess returned null")
        // ShizukuRemoteProcess 实现 java.lang.Process；用 Process 接口读 stdin/out
        return raw as java.lang.Process
    }

    /** 在 Shizuku 特权进程执行命令并捕获合并后的 stdout/stderr。供列目录等复用。 */
    internal fun execCapture(cmd: Array<String>): String {
        val process = newProcess(cmd)
        return try {
            val stdout = process.inputStream.use { it.readBytes() }
            val stderr = process.errorStream.use { it.readBytes() }
            process.waitFor()
            buildString {
                append(stdout.toString(Charsets.UTF_8))
                if (stderr.isNotEmpty()) {
                    if (isNotEmpty()) append('\n')
                    append(stderr.toString(Charsets.UTF_8))
                }
            }.trim()
        } finally {
            runCatching { process.destroy() }
        }
    }

    private fun execWithStdin(
        cmd: Array<String>,
        stdin: InputStream,
    ): Int {
        val process = newProcess(cmd)
        return try {
            process.outputStream.use { out ->
                stdin.use { it.copyTo(out) }
            }
            process.waitFor()
        } finally {
            runCatching { process.destroy() }
        }
    }
}
