package zhiqiu.app.fileharbor.ohos.apkanalyzer

import com.tencent.kuikly.core.module.CallbackFn
import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject

/**
 * 鸿蒙端 APK / DEX 分析原生桥接（Kuikly Module）。
 * ArkTS 侧经 NAPI 调用 Rust 库 fh_apk_rs（基于 Apache-2.0 纯 Rust 的 apkscope），
 * 提供 DEX 类/成员浏览、Dalvik 指令反汇编、APK 概览、AXML 清单解码（apkscope），
 * 以及 smali 文本汇编回 DEX（dexlib-oxide 的 assemble_smali）。
 */
class ApkAnalyzerNativeModule : Module() {

    override fun moduleName(): String = MODULE_NAME

    /** 解析 DEX：版本、字符串/类型/字段/方法/类计数，以及全部类的字段与方法列表。 */
    fun dexInfo(filePath: String, callback: CallbackFn) {
        asyncToNativeMethod("dexInfo", JSONObject().apply { put("filePath", filePath) }, callback)
    }

    fun dexJava(filePath: String, descriptor: String, callback: CallbackFn) {
        asyncToNativeMethod("dexJava", JSONObject().apply {
            put("filePath", filePath)
            put("descriptor", descriptor)
        }, callback)
    }

    /** 反汇编指定类的所有方法为 dexdump 格式文本，descriptor 形如 "Lcom/example/Main;"。 */
    fun dexDisasm(filePath: String, descriptor: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "dexDisasm",
            JSONObject().apply {
                put("filePath", filePath)
                put("descriptor", descriptor)
            },
            callback,
        )
    }

    /** 反汇编指定类为 baksmali 风格 smali 文本（asc-smali），descriptor 形如 "Lcom/example/Main;"。 */
    fun dexDisasmSmali(filePath: String, descriptor: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "dexDisasmSmali",
            JSONObject().apply {
                put("filePath", filePath)
                put("descriptor", descriptor)
            },
            callback,
        )
    }

    /** 解析 APK：包名/版本、dex 列表、native 库、签名方案位数，以及清单/图标等扩展字段。 */
    fun apkInfo(filePath: String, callback: CallbackFn) {
        asyncToNativeMethod("apkInfo", JSONObject().apply { put("filePath", filePath) }, callback)
    }

    /** 将包内条目安全解压到应用缓存临时目录，回调 result["ok"] / result["path"] / result["message"]。 */
    fun extractMember(filePath: String, member: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "extractMember",
            JSONObject().apply {
                put("filePath", filePath)
                put("member", member)
            },
            callback,
        )
    }

    /** 解码二进制 AndroidManifest.xml（AXML）为 xmltree 文本。 */
    fun axmlText(filePath: String, callback: CallbackFn) {
        asyncToNativeMethod("axmlText", JSONObject().apply { put("filePath", filePath) }, callback)
    }

    /** 列出 APK 内 resources.arsc（或裸 .arsc 文件）的资源表为 aapt2 风格文本。 */
    fun arscText(filePath: String, callback: CallbackFn) {
        asyncToNativeMethod("arscText", JSONObject().apply { put("filePath", filePath) }, callback)
    }

    /** 读取方舟字节码 .abc 的概览（版本、类/方法/字段、字面量数组）。 */
    fun abcInfo(filePath: String, callback: CallbackFn) {
        asyncToNativeMethod("abcInfo", JSONObject().apply { put("filePath", filePath) }, callback)
    }

    /** 反汇编 .abc 中匹配 filter 的方法块；filter 为空时返回方法签名清单。 */
    fun abcDisasm(filePath: String, filter: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "abcDisasm",
            JSONObject().apply {
                put("filePath", filePath)
                put("filter", filter)
            },
            callback,
        )
    }

    /** 全量导出 ark_disasm 兼容 pandasm (.pa) 到 outPath（不经 JSON）。 */
    fun abcExport(filePath: String, outPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "abcExport",
            JSONObject().apply {
                put("filePath", filePath)
                put("outPath", outPath)
            },
            callback,
        )
    }

    /** 从完整 pandasm (.pa) 文件回汇编为 .abc 并写入 outPath。 */
    fun abcAssemble(paPath: String, outPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "abcAssemble",
            JSONObject().apply {
                put("paPath", paPath)
                put("outPath", outPath)
            },
            callback,
        )
    }

    /** 列出 .abc 方法及其原始文件偏移（codeOff/codeLen/itemOff），用于十六进制联动定位。 */
    fun abcMethods(filePath: String, filter: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "abcMethods",
            JSONObject().apply {
                put("filePath", filePath)
                put("filter", filter)
            },
            callback,
        )
    }

    /** 定点字节补丁：patches 形如 "offset=byte,offset=byte"（十进制），只改目标字节 + 重算 Adler-32，其余字节不变。 */
    fun abcPatch(filePath: String, patches: String, outPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "abcPatch",
            JSONObject().apply {
                put("filePath", filePath)
                put("patches", patches)
                put("outPath", outPath)
            },
            callback,
        )
    }

    /** 把 smali 文本汇编回合法 DEX 二进制并写入 outPath，回调 result["ok"] / result["bytes"] / result["message"]。 */
    fun smaliAssemble(smaliText: String, outPath: String, callback: CallbackFn) {
        asyncToNativeMethod(
            "smaliAssemble",
            JSONObject().apply {
                put("smaliText", smaliText)
                put("outPath", outPath)
            },
            callback,
        )
    }

    companion object {
        const val MODULE_NAME = "KRApkAnalyzerModule"
    }
}
