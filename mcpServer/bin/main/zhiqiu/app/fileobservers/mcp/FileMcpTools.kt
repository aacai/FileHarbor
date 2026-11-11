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
import zhiqiu.app.fileobservers.headless.FileWorkspaceFacade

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

/** 非 APK：仅增删查改 */
internal fun Server.registerFileCrudTools() {
    addTool("fs_list", "列出目录", schema("path") {
        put("path", stringProp("目录绝对路径"))
    }) { req ->
        val path = req.arguments.str("path") ?: return@addTool err("缺少 path")
        FileWorkspaceFacade.list(path)
            .fold({ ok(it.joinToString("\n").ifBlank { "(empty)" }) }, { err(it.message ?: "$it") })
    }

    addTool("fs_read", "读取文本文件", schema("path") {
        put("path", stringProp("文件路径"))
        put("max_bytes", stringProp("可选大小上限，默认 2MB"))
    }) { req ->
        val path = req.arguments.str("path") ?: return@addTool err("缺少 path")
        val max = req.arguments.str("max_bytes")?.toIntOrNull() ?: 2_000_000
        FileWorkspaceFacade.readText(path, max).fold({ ok(it) }, { err(it.message ?: "$it") })
    }

    addTool("fs_write", "写入/创建文本文件", schema("path", "content") {
        put("path", stringProp("文件路径"))
        put("content", stringProp("全文内容"))
    }) { req ->
        val path = req.arguments.str("path") ?: return@addTool err("缺少 path")
        val content = req.arguments.str("content") ?: return@addTool err("缺少 content")
        FileWorkspaceFacade.writeText(path, content)
            .fold({ ok("已写入 $path") }, { err(it.message ?: "$it") })
    }

    addTool("fs_mkdir", "创建目录", schema("path") {
        put("path", stringProp("目录路径"))
    }) { req ->
        val path = req.arguments.str("path") ?: return@addTool err("缺少 path")
        FileWorkspaceFacade.createDir(path).fold({ ok("已创建 $path") }, { err(it.message ?: "$it") })
    }

    addTool("fs_delete", "删除文件或目录", schema("path") {
        put("path", stringProp("路径"))
    }) { req ->
        val path = req.arguments.str("path") ?: return@addTool err("缺少 path")
        FileWorkspaceFacade.delete(path).fold({ ok("已删除 $path") }, { err(it.message ?: "$it") })
    }
}
