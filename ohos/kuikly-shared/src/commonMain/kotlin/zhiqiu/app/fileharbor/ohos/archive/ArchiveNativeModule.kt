package zhiqiu.app.fileharbor.ohos.archive

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端压缩/解压原生能力桥接（Kuikly Module）。
 * ArkTS 侧 zip 容器基于系统 @ohos.zlib，单文件流格式基于 ohpm 现成库 @ohos/commons-compress，
 * 在 KuiklyViewDelegate 中以同名注册。
 */
class ArchiveNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 把源文件或目录压缩为 zip 文件，回调 result["ok"] / result["message"]。 */
    fun compressZip(srcPath: String, outZipPath: String, level: Int = 6, callback: CallbackFn) {
        asyncToNativeMethod(
            "compressZip",
            JSONObject().apply {
                put("srcPath", srcPath)
                put("outZipPath", outZipPath)
                put("level", level)
            },
            callback,
        )
    }

    /** 把多个文件/目录打包为 zip，pathsJson 为路径数组 JSON 字符串。 */
    fun compressFiles(pathsJson: String, outZipPath: String, level: Int = 6, callback: CallbackFn) {
        asyncToNativeMethod(
            "compressFiles",
            JSONObject().apply {
                put("paths", pathsJson)
                put("outZipPath", outZipPath)
                put("level", level)
            },
            callback,
        )
    }

    /** 解压 zip 到目标目录，回调 result["ok"] / result["entries"] / result["message"]。 */
    fun extractZip(zipPath: String, outDir: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "extractZip",
            JSONObject().apply {
                put("zipPath", zipPath)
                put("outDir", outDir)
            },
            callback,
        )
    }

    /** 列出 zip 内条目，回调 result["ok"] / result["entries"]（每项含 name/size/compressedSize）。 */
    fun listEntries(zipPath: String, callback: CallbackFn) {
        asyncToNativeMethod("listEntries", JSONObject().apply { put("zipPath", zipPath) }, callback)
    }

    /** 列出 zip/apk 容器内当前目录的直接子项，回调 result["ok"] / result["entries"] / result["message"]。 */
    fun listArchiveChildren(zipPath: String, innerPath: String = "", callback: CallbackFn) {
        asyncToNativeMethod(
            "listArchiveChildren",
            JSONObject().apply {
                put("zipPath", zipPath)
                put("innerPath", innerPath)
            },
            callback,
        )
    }

    /** gzip 压缩单个文件到 outGzPath，回调 result["ok"] / result["message"]。 */
    fun gzipFile(srcPath: String, outGzPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "gzipFile",
            JSONObject().apply {
                put("srcPath", srcPath)
                put("outGzPath", outGzPath)
            },
            callback,
        )
    }

    /** gzip 解压单个 .gz 文件到 outPath，回调 result["ok"] / result["message"]。 */
    fun gunzipFile(gzPath: String, outPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "gunzipFile",
            JSONObject().apply {
                put("gzPath", gzPath)
                put("outPath", outPath)
            },
            callback,
        )
    }

    /** 使用 @ohos/commons-compress 压缩单个文件。
     * format 支持 gz / deflate / zstd / lz4 / snappy，回调 result["ok"] / result["message"]。
     */
    fun compressStreamFile(srcPath: String, outPath: String, format: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "compressStreamFile",
            JSONObject().apply {
                put("srcPath", srcPath)
                put("outPath", outPath)
                put("format", format)
            },
            callback,
        )
    }

    /** 使用 @ohos/commons-compress 解压单个文件，format 同上。 */
    fun decompressStreamFile(srcPath: String, outPath: String, format: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "decompressStreamFile",
            JSONObject().apply {
                put("srcPath", srcPath)
                put("outPath", outPath)
                put("format", format)
            },
            callback,
        )
    }

    /** 使用 @ohos/commons-compress 打包文件/目录为 tar，pathsJson 为路径 JSON 数组。 */
    fun compressTar(pathsJson: String, outTarPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "compressTar",
            JSONObject().apply {
                put("paths", pathsJson)
                put("outTarPath", outTarPath)
            },
            callback,
        )
    }

    /** 使用 @ohos/commons-compress 解包 tar 到目标目录，回调 result["ok"] / result["message"]。 */
    fun extractTar(tarPath: String, outDir: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "extractTar",
            JSONObject().apply {
                put("tarPath", tarPath)
                put("outDir", outDir)
            },
            callback,
        )
    }

    companion object {
        const val MODULE_NAME = "KRArchiveModule"
    }
}
