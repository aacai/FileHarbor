package zhiqiu.app.fileharbor.ohos.scan

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端扫码 / 二维码生成桥接（Kuikly Module）。
 * ArkTS 侧基于 @kit.ScanKit（scanBarcode 默认 UI 扫码 + generateBarcode 生成码图），
 * 在 KuiklyViewDelegate 中以同名注册。默认 UI 扫码由系统预授相机权限，无需申请。
 */
class ScanNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 拉起系统默认扫码 UI，回调 result["ok"] / result["value"] / result["scanType"] / result["message"]。 */
    fun startScan(callback: CallbackFn) {
        asyncToNativeMethod("startScan", JSONObject(), callback)
    }

    /** 生成二维码/条码并保存为 PNG 文件，回调 result["ok"] / result["outPath"] / result["message"]。 */
    fun generateBarcode(content: String, outPath: String, width: Int = 600, height: Int = 600, callback: CallbackFn) {
        asyncToNativeMethod(
            "generateBarcode",
            JSONObject().apply {
                put("content", content)
                put("outPath", outPath)
                put("width", width)
                put("height", height)
            },
            callback,
        )
    }

    companion object {
        const val MODULE_NAME = "KRScanModule"
    }
}
