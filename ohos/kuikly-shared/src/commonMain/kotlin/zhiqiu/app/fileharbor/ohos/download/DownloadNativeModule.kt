package zhiqiu.app.fileharbor.ohos.download

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端多线程 / m3u8 下载原生能力桥接（Kuikly Module）。
 * Native 侧在 KuiklyViewDelegate.getCustomRenderModuleCreatorRegisterMap() 中以同名注册。
 *
 * 执行引擎在 ArkTS 侧异步运行（OHOS @ohos.net.http 为异步 API），
 * Kotlin 侧通过 [getProgress] 同步轮询进度以驱动 Compose UI。
 */
class DownloadNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 启动下载任务，回调 result["taskId"] / result["ok"] / result["message"]。 */
    fun start(url: String, destDir: String, threads: Int, callback: CallbackFn) {
        asyncToNativeMethod(
            "start",
            JSONObject().apply {
                put("url", url)
                put("destDir", destDir)
                put("threads", threads)
            },
            callback,
        )
    }

    /** 同步查询任务进度（JSON 字符串）。 */
    fun getProgress(taskId: String): String? =
        syncToNativeMethod("getProgress", JSONObject().apply { put("taskId", taskId) }, null)

    /** 同步查询全部任务列表（JSON 字符串）。 */
    fun listTasks(): String? = syncToNativeMethod("listTasks", JSONObject(), null)

    /** 同步获取默认下载目录（JSON 字符串，含 dir 字段）。 */
    fun getDefaultDir(): String? = syncToNativeMethod("getDefaultDir", JSONObject(), null)

    /** 暂停 / 继续 / 取消任务。 */
    fun pause(taskId: String): String? =
        syncToNativeMethod("pause", JSONObject().apply { put("taskId", taskId) }, null)

    fun resume(taskId: String): String? =
        syncToNativeMethod("resume", JSONObject().apply { put("taskId", taskId) }, null)

    fun cancel(taskId: String): String? =
        syncToNativeMethod("cancel", JSONObject().apply { put("taskId", taskId) }, null)

    companion object {
        const val MODULE_NAME = "KRDownloadModule"
    }
}
