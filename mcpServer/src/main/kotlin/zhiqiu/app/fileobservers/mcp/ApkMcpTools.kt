package zhiqiu.app.fileobservers.mcp

import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import zhiqiu.app.fileobservers.headless.ApkEditFacade

private fun JsonObject?.str(key: String): String? =
    this?.get(key)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

private fun stringProp(description: String) = buildJsonObject {
    put("type", "string")
    put("description", description)
}

private fun schema(vararg required: String, block: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit) =
    ToolSchema(properties = buildJsonObject(block), required = required.toList())

private fun ok(text: String) = CallToolResult(content = listOf(TextContent(text)), isError = false)
private fun err(text: String) = CallToolResult(content = listOf(TextContent(text)), isError = true)

internal fun Server.registerApkTools() {
    addTool("apk_info", "读取 APK 基本信息", schema("apk_path") {
        put("apk_path", stringProp("APK 绝对路径"))
    }) { req ->
        val path = req.arguments.str("apk_path") ?: return@addTool err("缺少 apk_path")
        ApkEditFacade.info(path).fold({ ok(it) }, { err(it.message ?: "$it") })
    }

    addTool("apk_list_entries", "列出 APK 内 entry", schema("apk_path") {
        put("apk_path", stringProp("APK 绝对路径"))
        put("prefix", stringProp("可选前缀过滤"))
        put("limit", stringProp("可选上限，默认 500"))
    }) { req ->
        val path = req.arguments.str("apk_path") ?: return@addTool err("缺少 apk_path")
        val prefix = req.arguments.str("prefix").orEmpty()
        val limit = req.arguments.str("limit")?.toIntOrNull() ?: 500
        ApkEditFacade.listEntries(path, prefix, limit)
            .fold({ ok(it.joinToString("\n").ifBlank { "(empty)" }) }, { err(it.message ?: "$it") })
    }

    addTool("apk_read_xml", "解码 APK 内二进制 XML", schema("apk_path", "entry") {
        put("apk_path", stringProp("APK 路径"))
        put("entry", stringProp("如 AndroidManifest.xml"))
    }) { req ->
        val path = req.arguments.str("apk_path") ?: return@addTool err("缺少 apk_path")
        val entry = req.arguments.str("entry") ?: return@addTool err("缺少 entry")
        ApkEditFacade.readXml(path, entry).fold({ ok(it) }, { err(it.message ?: "$it") })
    }

    addTool("apk_write_xml", "回写文本 XML 到 APK 并 testkey 重签", schema("apk_path", "entry", "xml_text") {
        put("apk_path", stringProp("APK 路径"))
        put("entry", stringProp("entry 名"))
        put("xml_text", stringProp("完整 XML 文本"))
    }) { req ->
        val path = req.arguments.str("apk_path") ?: return@addTool err("缺少 apk_path")
        val entry = req.arguments.str("entry") ?: return@addTool err("缺少 entry")
        val xml = req.arguments.str("xml_text") ?: return@addTool err("缺少 xml_text")
        ApkEditFacade.writeXml(path, entry, xml)
            .fold({ ok("已写回 $entry: $path") }, { err(it.message ?: "$it") })
    }

    addTool(
        "apk_sign",
        "签名 APK。不传 keystore 则用默认 testkey；传 keystore_path/alias/store_password 则用指定库。",
        schema("input_apk", "output_apk") {
            put("input_apk", stringProp("输入 APK"))
            put("output_apk", stringProp("输出 APK"))
            put("keystore_path", stringProp("可选 JKS 路径"))
            put("alias", stringProp("可选别名"))
            put("store_password", stringProp("可选库密码"))
            put("key_password", stringProp("可选密钥密码，默认同 store_password"))
        },
    ) { req ->
        val input = req.arguments.str("input_apk") ?: return@addTool err("缺少 input_apk")
        val output = req.arguments.str("output_apk") ?: return@addTool err("缺少 output_apk")
        ApkEditFacade.sign(
            inputApk = input,
            outputApk = output,
            keystorePath = req.arguments.str("keystore_path"),
            alias = req.arguments.str("alias"),
            storePassword = req.arguments.str("store_password"),
            keyPassword = req.arguments.str("key_password"),
        ).fold({ ok("已签名: $output") }, { err(it.message ?: "$it") })
    }

    addTool("apk_decompile_export", "JADX 整包导出", schema("apk_path", "out_dir") {
        put("apk_path", stringProp("APK 路径"))
        put("out_dir", stringProp("导出根目录"))
        put("app_name", stringProp("可选子目录名"))
    }) { req ->
        val path = req.arguments.str("apk_path") ?: return@addTool err("缺少 apk_path")
        val out = req.arguments.str("out_dir") ?: return@addTool err("缺少 out_dir")
        ApkEditFacade.decompileExport(path, out, req.arguments.str("app_name"))
            .fold({ ok(it) }, { err(it.message ?: "$it") })
    }

    addTool("dex_list_classes", "列出 DEX 类名", schema("dex_path") {
        put("dex_path", stringProp("classes*.dex 路径"))
        put("query", stringProp("可选过滤子串"))
        put("limit", stringProp("可选上限"))
    }) { req ->
        val path = req.arguments.str("dex_path") ?: return@addTool err("缺少 dex_path")
        ApkEditFacade.listDexClasses(
            path,
            req.arguments.str("query").orEmpty(),
            req.arguments.str("limit")?.toIntOrNull() ?: 500,
        ).fold({ ok(it.joinToString("\n").ifBlank { "(empty)" }) }, { err(it.message ?: "$it") })
    }

    addTool("dex_read_smali", "读取类的 smali", schema("dex_path", "class_name") {
        put("dex_path", stringProp("DEX 路径"))
        put("class_name", stringProp("如 com.foo.Bar 或 Lcom/foo/Bar;"))
    }) { req ->
        val path = req.arguments.str("dex_path") ?: return@addTool err("缺少 dex_path")
        val cls = req.arguments.str("class_name") ?: return@addTool err("缺少 class_name")
        ApkEditFacade.readSmali(path, cls).fold({ ok(it) }, { err(it.message ?: "$it") })
    }

    addTool("dex_write_smali", "把 smali 写回 DEX 文件", schema("dex_path", "class_name", "smali") {
        put("dex_path", stringProp("DEX 路径"))
        put("class_name", stringProp("类名"))
        put("smali", stringProp("完整 smali 文本"))
    }) { req ->
        val path = req.arguments.str("dex_path") ?: return@addTool err("缺少 dex_path")
        val cls = req.arguments.str("class_name") ?: return@addTool err("缺少 class_name")
        val smali = req.arguments.str("smali") ?: return@addTool err("缺少 smali")
        ApkEditFacade.writeSmali(path, cls, smali)
            .fold({ ok("已写回 $cls → $path") }, { err(it.message ?: "$it") })
    }

    addTool(
        "apk_write_smali",
        "修改 APK 内指定 dex entry 的 smali，并 testkey 重签",
        schema("apk_path", "dex_entry", "class_name", "smali") {
            put("apk_path", stringProp("APK 路径"))
            put("dex_entry", stringProp("如 classes.dex"))
            put("class_name", stringProp("类名"))
            put("smali", stringProp("完整 smali"))
        },
    ) { req ->
        val apk = req.arguments.str("apk_path") ?: return@addTool err("缺少 apk_path")
        val entry = req.arguments.str("dex_entry") ?: return@addTool err("缺少 dex_entry")
        val cls = req.arguments.str("class_name") ?: return@addTool err("缺少 class_name")
        val smali = req.arguments.str("smali") ?: return@addTool err("缺少 smali")
        ApkEditFacade.writeSmaliInApk(apk, entry, cls, smali)
            .fold({ ok("已更新 $entry::$cls 并重签") }, { err(it.message ?: "$it") })
    }

    addTool(
        "arsc_set_value",
        "修改 resources.arsc 条目。字符串改值要求新旧 UTF-16 长度相同；数字可用十进制或 0x。",
        schema("arsc_path", "resource_id", "original_value", "new_value") {
            put("arsc_path", stringProp("resources.arsc 路径（可先从 APK 抽出）"))
            put("resource_id", stringProp("如 0x7f0a0001 或十进制"))
            put("original_value", stringProp("当前值（字符串改写时用于定位）"))
            put("new_value", stringProp("新值"))
        },
    ) { req ->
        val path = req.arguments.str("arsc_path") ?: return@addTool err("缺少 arsc_path")
        val idRaw = req.arguments.str("resource_id") ?: return@addTool err("缺少 resource_id")
        val original = req.arguments.str("original_value") ?: return@addTool err("缺少 original_value")
        val neu = req.arguments.str("new_value") ?: return@addTool err("缺少 new_value")
        val id = idRaw.removePrefix("0x").toIntOrNull(if (idRaw.startsWith("0x")) 16 else 10)
            ?: return@addTool err("无效 resource_id")
        ApkEditFacade.arscSetValue(path, id, original, neu)
            .fold({ ok("已写入 #$id") }, { err(it.message ?: "$it") })
    }

    addTool("arsc_dump", "解码 ARSC 文本 dump", schema("arsc_path") {
        put("arsc_path", stringProp("resources.arsc 路径"))
    }) { req ->
        val path = req.arguments.str("arsc_path") ?: return@addTool err("缺少 arsc_path")
        ApkEditFacade.decodeArscDump(path).fold({ ok(it) }, { err(it.message ?: "$it") })
    }
}
