package zhiqiu.app.fileobservers.core.lan.transport

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

/**
 * WebSocket 自连接消息测试
 */
class LanSelfConnectMessageTest {

    @Serializable
    data class WebSocketMessage(
        val messageId: String,
        val content: String,
        val senderDevice: DeviceInfo,
        val timestamp: Long
    )

    private val progressFile = File("/tmp/selftest_progress.log")
    private val receivedMessages = CopyOnWriteArrayList<String>()
    private val json = Json { isLenient = true; ignoreUnknownKeys = true }

    private fun log(msg: String) {
        val line = "[${java.time.LocalDateTime.now()}] $msg\n"
        progressFile.appendText(line)
        println(line.trim())
    }

    @Test
    fun testSelfSendAndReceive() = runBlocking {
        progressFile.appendText("\n=== WebSocket 消息自连接测试 ===\n")
        val wsPort = 28101

        // 1. 启动 WebSocket 服务器
        val tlsManager = TlsCertificateManager()
        val wsChannel = WebSocketMessageChannel(tlsManager, port = wsPort)

        val serverDeviceInfo = DeviceInfo(
            deviceId = "server-ws-001",
            deviceName = "WSServer",
            deviceType = "desktop",
            ipAddress = "127.0.0.1",
            port = wsPort
        )

        log("步骤1: 启动 WebSocket 服务器 (port=$wsPort)")
        val started = wsChannel.start(serverDeviceInfo, bindHost = "127.0.0.1")
        assertTrue(started, "WS服务器应该启动成功")
        log("✓ WS服务器已启动")

        // 2. 收集收到的消息
        val collectJob = launch {
            wsChannel.receivedMessages.collect { msg ->
                receivedMessages.add(msg.content)
                log("✓ 服务器收到消息: ${msg.content} (from=${msg.senderDevice.deviceName})")
            }
        }

        delay(1000) // 等待服务器完全就绪

        // 3. 创建客户端WebSocket连接到自己
        log("步骤2: 创建WS客户端连接到自己 (127.0.0.1:$wsPort)")
        val client = HttpClient(CIO) {
            install(WebSockets)
        }

        val clientDeviceInfo = DeviceInfo(
            deviceId = "client-ws-001",
            deviceName = "WSClient",
            deviceType = "mobile",
            ipAddress = "127.0.0.1",
            port = wsPort
        )

        try {
            client.webSocket("ws://127.0.0.1:$wsPort/ws/message?deviceId=${clientDeviceInfo.deviceId}") {
                log("✓ WebSocket客户端已连接")

                // 4. 发送3条消息（JSON格式）
                val messages = listOf("Hello self!", "消息2: 测试中文", "消息3: ${UUID.randomUUID()}")
                for ((index, msg) in messages.withIndex()) {
                    val wsMessage = WebSocketMessage(
                        messageId = UUID.randomUUID().toString(),
                        content = msg,
                        senderDevice = clientDeviceInfo,
                        timestamp = System.currentTimeMillis()
                    )
                    val messageJson = json.encodeToString(wsMessage)
                    log("步骤3.${index + 1}: 发送消息: $msg")
                    send(Frame.Text(messageJson))
                    delay(300)
                    log("  ✓ 消息${index + 1}已发送")
                }

                // 5. 等待接收消息
                log("步骤4: 等待接收消息...")
                delay(3000)

                // 验证
                log("步骤5: 验证结果")
                log("收到的消息数量: ${receivedMessages.size}")
                for (msg in receivedMessages) {
                    log("  收到: $msg")
                }

                assertEquals(3, receivedMessages.size, "应该收到3条消息")
                assertEquals("Hello self!", receivedMessages[0])
                assertEquals("消息2: 测试中文", receivedMessages[1])
                assertTrue(receivedMessages[2].startsWith("消息3:"))

                log("=== WebSocket 消息自连接测试全部通过! ===")
            }
        } finally {
            collectJob.cancel()
            client.close()
            wsChannel.stop()
            log("WS服务器已关闭")
        }
    }
}
