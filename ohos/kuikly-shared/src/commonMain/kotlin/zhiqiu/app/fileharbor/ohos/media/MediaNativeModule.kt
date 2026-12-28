package zhiqiu.app.fileharbor.ohos.media

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端图片与音频系统能力桥接（Kuikly Module）。
 * ArkTS 侧基于 @kit.ImageKit（图片信息/缩略图）与 @kit.MediaKit（AVPlayer 播放、AVRecorder 录音），
 * 在 KuiklyViewDelegate 中以同名注册。
 */
class MediaNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 读取图片宽高与格式，回调 result["ok"] / result["width"] / result["height"] / result["format"] / result["message"]。 */
    fun imageInfo(filePath: String, callback: CallbackFn) {
        asyncToNativeMethod("imageInfo", JSONObject().apply { put("filePath", filePath) }, callback)
    }

    /** 生成缩略图并保存为 PNG，回调 result["ok"] / result["outPath"] / result["message"]。 */
    fun imageThumbnail(filePath: String, outPath: String, maxSide: Int = 320, callback: CallbackFn) {
        asyncToNativeMethod(
            "imageThumbnail",
            JSONObject().apply {
                put("filePath", filePath)
                put("outPath", outPath)
                put("maxSide", maxSide)
            },
            callback,
        )
    }

    /** 打开音频并播放，回调 result["ok"] / result["duration"] / result["message"]。 */
    fun audioPlay(filePath: String, callback: CallbackFn) {
        asyncToNativeMethod("audioPlay", JSONObject().apply { put("filePath", filePath) }, callback)
    }

    /** 暂停播放，回调 result["ok"]。 */
    fun audioPause(callback: CallbackFn) {
        asyncToNativeMethod("audioPause", JSONObject(), callback)
    }

    /** 停止播放并释放资源，回调 result["ok"]。 */
    fun audioStop(callback: CallbackFn) {
        asyncToNativeMethod("audioStop", JSONObject(), callback)
    }

    /** 跳转到指定毫秒位置，回调 result["ok"] / result["position"]。 */
    fun audioSeek(positionMs: Int, callback: CallbackFn) {
        asyncToNativeMethod("audioSeek", JSONObject().apply { put("positionMs", positionMs) }, callback)
    }

    /** 查询当前播放位置与总时长，回调 result["ok"] / result["position"] / result["duration"]。 */
    fun audioStatus(callback: CallbackFn) {
        asyncToNativeMethod("audioStatus", JSONObject(), callback)
    }

    /** 开始录音（输出 .m4a/AAC），回调 result["ok"] / result["message"]。 */
    fun audioRecordStart(outPath: String, callback: CallbackFn) {
        asyncToNativeMethod("audioRecordStart", JSONObject().apply { put("outPath", outPath) }, callback)
    }

    /** 停止录音，回调 result["ok"] / result["outPath"] / result["message"]。 */
    fun audioRecordStop(callback: CallbackFn) {
        asyncToNativeMethod("audioRecordStop", JSONObject(), callback)
    }

    companion object {
        const val MODULE_NAME = "KRMediaModule"
    }
}
