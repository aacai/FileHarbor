package zhiqiu.app.fileobservers.mcp

import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.StdioServerTransport
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import java.util.logging.Level
import java.util.logging.Logger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.io.asSink
import kotlinx.io.asSource
import kotlinx.io.buffered

/**
 * FileObservers MCP（stdio）：给 Cursor / 其它 MCP 客户端对接 APK 编辑能力。
 *
 * 启动：`./gradlew :mcpServer:run --quiet`
 * 注意：stdout 专供 MCP JSON-RPC，日志请走 stderr。
 */
fun main() = runBlocking {
    // 避免第三方库把日志打到 stdout 污染协议
    System.setProperty("org.slf4j.simpleLogger.defaultLogLevel", "error")
    System.setProperty("java.util.logging.config.file", "")
    Logger.getLogger("").level = Level.SEVERE

    val server =
        Server(
            serverInfo =
                Implementation(
                    name = "fileobservers-apk",
                    version = "0.1.0",
                ),
            options =
                ServerOptions(
                    capabilities =
                        ServerCapabilities(
                            tools = ServerCapabilities.Tools(listChanged = false),
                        ),
                ),
        )
    server.registerApkTools()
    server.registerFileCrudTools()

    val transport =
        StdioServerTransport(
            input = System.`in`.asSource().buffered(),
            output = System.out.asSink().buffered(),
        )
    val closed = CompletableDeferred<Unit>()
    val session = server.createSession(transport)
    session.onClose { closed.complete(Unit) }
    System.err.println("[fileobservers-mcp] stdio ready (apk tools)")
    closed.await()
}
