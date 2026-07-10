package zhiqiu.app.fileobservers.core.lan.discovery

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import zhiqiu.app.fileobservers.core.lan.transport.*
import zhiqiu.app.fileobservers.domain.model.DeviceType
import zhiqiu.app.fileobservers.domain.model.LanDevice
import zhiqiu.app.fileobservers.domain.model.TransferProgress
import zhiqiu.app.fileobservers.domain.model.TransferStatus
import java.io.File
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.MulticastSocket
import java.nio.file.Files
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * 局域网功能测试（发现 + WebSocket 消息传输）
 * 合并原 LanDiscoveryTest 与 LanSelfConnectMessageTest，避免同类功能分散在多个测试类。
 */
class LanDiscoveryTest {

    @Serializable
    data class WebSocketMessage(
        val messageId: String,
        val content: String,
        val senderDevice: DeviceInfo,
        val timestamp: Long
    )

    private val progressFile = File("/tmp/selftest_progress.log")
    private val receivedMessages = CopyOnWriteArrayList<String>()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun log(msg: String) {
        val line = "[${java.time.LocalDateTime.now()}] $msg\n"
        progressFile.appendText(line)
        println(line.trim())
    }

    // ===================== 发现服务测试 =====================

    /**
     * 测试1: 心跳公告JSON序列化/反序列化
     */
    @Test
    fun testAnnouncementSerialization() = runBlocking {
        progressFile.appendText("\n=== 发现服务测试: 公告序列化 ===\n")

        val deviceId = "test-${UUID.randomUUID()}"
        val ann = buildLocalAnnouncement(
            deviceId = deviceId,
            alias = "TestDevice",
            port = 53417,
            deviceType = "desktop"
        )

        log("原始公告: deviceId=$deviceId alias=TestDevice port=53417")

        // 序列化
        val jsonStr = ann.toJson()
        log("序列化JSON: ${jsonStr.take(120)}...")
        assertTrue(jsonStr.contains(deviceId), "JSON应该包含deviceId")
        assertTrue(jsonStr.contains("TestDevice"), "JSON应该包含设备名")

        // 反序列化并验证字段完整
        val parsed = LocalSendAnnouncement.fromJson(jsonStr)
        assertTrue(parsed != null, "反序列化不应该为空")
        assertEquals(deviceId, parsed!!.deviceId)
        assertEquals("TestDevice", parsed.deviceName)
        assertEquals(53417, parsed.httpPort)
        assertEquals(DiscoveryConfig.PROTOCOL_VERSION, parsed.appProtocol)
        assertTrue(parsed.announce, "announce应该为true")

        log("✓ 公告序列化/反序列化测试通过")
    }

    /**
     * 测试2: UDP广播发送/接收（自己发自己收）
     * 使用本地广播而不是组播，避免macOS组播限制
     */
    @Test
    fun testBroadcastSendReceive() = runBlocking {
        progressFile.appendText("\n=== 发现服务测试: UDP广播发送/接收 ===\n")
        val port = 28201

        val receivedPackets = CopyOnWriteArrayList<String>()

        // 1. 启动接收端（监听本地广播）
        log("步骤1: 启动UDP接收端 (端口=$port)")
        val receiverSocket = MulticastSocket(port)
        receiverSocket.reuseAddress = true
        receiverSocket.soTimeout = 3000

        val receiveJob = launch(Dispatchers.IO) {
            try {
                log("✓ 接收端已启动，等待数据...")
                val buffer = ByteArray(8192)
                repeat(5) { // 最多收5个包
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        receiverSocket.receive(packet)
                        val msg = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val from = packet.address?.hostAddress ?: "unknown"
                        receivedPackets.add(msg)
                        log("✓ 收到UDP包 from=$from: ${msg.take(80)}...")
                    } catch (_: java.net.SocketTimeoutException) {
                        // 超时继续
                    }
                }
            } finally {
                receiverSocket.close()
            }
        }

        delay(500) // 等待接收端就绪

        // 2. 发送端
        log("步骤2: 启动UDP发送端")
        val senderSocket = MulticastSocket()
        senderSocket.reuseAddress = true

        try {
            val broadcastAddr = InetAddress.getByName("127.0.0.1") // 使用本地回环

            // 发送3条心跳公告
            for (i in 1..3) {
                val deviceId = "sender-${UUID.randomUUID()}"
                val ann = buildLocalAnnouncement(
                    deviceId = deviceId,
                    alias = "Sender-$i",
                    port = 53417,
                    deviceType = "mobile"
                )
                val data = ann.toJson().toByteArray(Charsets.UTF_8)
                val packet = DatagramPacket(data, data.size, broadcastAddr, port)
                senderSocket.send(packet)
                log("✓ 发送心跳 #$i: deviceId=${deviceId.take(8)}... alias=Sender-$i")
                delay(200)
            }

            // 等待接收
            log("步骤3: 等待接收...")
            receiveJob.join()

            // 3. 验证
            log("步骤4: 验证结果")
            assertEquals(3, receivedPackets.size, "应该收到3个UDP包")

            // 验证每个包都能正确解析
            for ((index, raw) in receivedPackets.withIndex()) {
                val parsed = LocalSendAnnouncement.fromJson(raw)
                assertTrue(parsed != null, "第${index + 1}个包应该能解析")
                assertTrue(parsed!!.deviceId.startsWith("sender-"), "第${index + 1}个包的deviceId应该以sender-开头")
                log("  ✓ 包${index + 1}: deviceId=${parsed.deviceId.take(8)} alias=${parsed.deviceName}")
            }

            log("=== UDP广播发送/接收测试通过! ===")
        } finally {
            senderSocket.close()
        }
    }

    /**
     * 测试3: LanDevice模型转换
     */
    @Test
    fun testLanDeviceConversion() = runBlocking {
        progressFile.appendText("\n=== 发现服务测试: LanDevice转换 ===\n")

        val deviceId = "device-${UUID.randomUUID()}"
        val ann = buildLocalAnnouncement(
            deviceId = deviceId,
            alias = "MyPhone",
            port = 53417,
            deviceType = "phone",
            protocol = "http"
        )

        val lanDevice = ann.toLanDevice("192.168.1.100")
        assertEquals(deviceId, lanDevice.deviceId)
        assertEquals("MyPhone", lanDevice.deviceName)
        assertEquals("192.168.1.100", lanDevice.ipAddress)
        assertEquals(53417, lanDevice.port)

        log("✓ LanDevice转换测试通过: name=${lanDevice.deviceName} ip=${lanDevice.ipAddress}")
    }

    /**
     * 测试4: DiscoveryConfig配置正确性
     */
    @Test
    fun testDiscoveryConfig() = runBlocking {
        progressFile.appendText("\n=== 发现服务测试: 配置验证 ===\n")

        assertEquals(53417, DiscoveryConfig.UDP_PORT, "UDP端口应该是53417")
        assertEquals(53417, DiscoveryConfig.HTTP_PORT, "HTTP端口应该是53417")
        assertEquals(53418, DiscoveryConfig.WS_PORT, "WS端口应该是53418")
        assertEquals("224.0.0.167", DiscoveryConfig.MULTICAST_ADDRESS, "组播地址应该是224.0.0.167")
        assertEquals(2000L, DiscoveryConfig.BROADCAST_INTERVAL_MS, "心跳间隔应该是2000ms")
        assertEquals("/fo/lan/pair", DiscoveryConfig.PAIR_PATH, "配对路径应该是/fo/lan/pair")
        assertEquals("/fo/lan/ping", DiscoveryConfig.PING_PATH, "健康检查路径应该是/fo/lan/ping")

        log("✓ DiscoveryConfig配置验证通过")
    }

    // ===================== WebSocket 消息传输测试 =====================

    /**
     * 测试5: WebSocket 自连接消息收发
     */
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

        runCatching {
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
        }.onFailure { throw it }
        collectJob.cancel()
        client.close()
        log("WS服务器已关闭")
    }

    /**
     * 测试6: connectSession 在服务器在线时应当成功且快速返回。
     * 对应修复点：发起连接后应立即进入聊天页，WS 握手成功不应阻塞。
     */
    @Test
    fun testConnectSessionSuccess() = runBlocking {
        progressFile.appendText("\n=== connectSession 成功路径回归测试 ===\n")
        val wsPort = 28102
        val tlsManager = TlsCertificateManager()
        val serverDeviceInfo = DeviceInfo(
            deviceId = "server-ws-002",
            deviceName = "WSServer",
            deviceType = "desktop",
            ipAddress = "127.0.0.1",
            port = wsPort
        )
        val target = LanDevice(
            deviceId = "client-ws-002",
            deviceName = "WSClient",
            deviceType = DeviceType.COMPUTER,
            ipAddress = "127.0.0.1",
            port = wsPort,
            protocolVersion = "1.0",
            lastSeenTime = System.currentTimeMillis(),
            wsPort = wsPort
        )

        WebSocketMessageChannel(tlsManager, port = wsPort).use { wsChannel ->
            log("步骤1: 启动 WS 服务器 (port=$wsPort)")
            val started = wsChannel.start(serverDeviceInfo, bindHost = "127.0.0.1")
            assertTrue(started, "WS服务器应该启动成功")
            delay(1000) // 等待服务器完全就绪

            log("步骤2: connectSession 连接到 127.0.0.1:$wsPort")
            val elapsed = measureTimeMillis {
                val result = runCatching { wsChannel.connectSession(target) }
                    .getOrElse { Result.failure(it) }
                assertTrue(result.isSuccess, "connectSession 应成功: ${result.exceptionOrNull()?.message}")
            }
            log("✓ connectSession 成功，耗时 ${elapsed}ms")
            // 成功路径不应耗时过久（无异常挂起）
            assertTrue(elapsed < 5_000, "connectSession 成功路径不应耗时过久 (${elapsed}ms)")
        }
        log("=== connectSession 成功路径回归测试通过 ===")
    }

    /**
     * 测试7: connectSession 指向不可达目标时，必须在超时内返回失败，
     * 而绝不能无限挂起（这正是此前"发起端一直显示正在连接"的根因）。
     */
    @Test
    fun testConnectSessionTimeoutDoesNotHang() = runBlocking {
        progressFile.appendText("\n=== connectSession 超时不应挂起回归测试 ===\n")
        val wsPort = 28103
        val tlsManager = TlsCertificateManager()
        val serverDeviceInfo = DeviceInfo(
            deviceId = "server-ws-003",
            deviceName = "WSServer",
            deviceType = "desktop",
            ipAddress = "127.0.0.1",
            port = wsPort
        )
        val closedPort = 28199
        val target = LanDevice(
            deviceId = "client-ws-003",
            deviceName = "WSClient",
            deviceType = DeviceType.COMPUTER,
            ipAddress = "127.0.0.1",
            port = closedPort,
            protocolVersion = "1.0",
            lastSeenTime = System.currentTimeMillis(),
            wsPort = closedPort
        )

        WebSocketMessageChannel(tlsManager, port = wsPort).use { wsChannel ->
            // 仅设置 currentDeviceInfo；目标指向一个没有服务监听的端口，触发握手超时
            wsChannel.start(serverDeviceInfo, bindHost = "127.0.0.1")
            delay(500)

            log("步骤1: connectSession 连接到无服务的端口 127.0.0.1:$closedPort")
            val elapsed = measureTimeMillis {
                val result = runCatching { wsChannel.connectSession(target) }
                    .getOrElse { Result.failure(it) }
                assertTrue(result.isFailure, "不可达目标应返回失败而非挂起")
            }
            log("✓ connectSession 对不可达目标返回失败，耗时 ${elapsed}ms")
            // 核心回归点：必须在 withTimeout(8_000) 范围内返回，不能无限挂起（否则连接页卡死）
            assertTrue(elapsed < 15_000, "connectSession 必须带超时返回，不应无限挂起 (${elapsed}ms)")
        }
        log("=== connectSession 超时不应挂起回归测试通过 ===")
    }

    /**
     * 测试8: 双端 connectSession 互连后，双向 sendMessage 能否正确收发。
     * 模拟真实场景：设备A和设备B各自启动WS server，互相connectSession建立连接，
     * 然后双方各发一条消息，验证对方都能正确收到。
     */
    @Test
    fun testBidirectionalMessaging() = runBlocking {
        progressFile.appendText("\n=== 双端互连双向消息测试 ===\n")
        val portA = 28111
        val portB = 28112
        val tlsManager = TlsCertificateManager()

        // 1. 启动两个 WS server（各自模拟一台设备）
        val deviceAInfo = DeviceInfo(
            deviceId = "device-A",
            deviceName = "DeviceA",
            deviceType = "desktop",
            ipAddress = "127.0.0.1",
            port = portA
        )
        val deviceBInfo = DeviceInfo(
            deviceId = "device-B",
            deviceName = "DeviceB",
            deviceType = "mobile",
            ipAddress = "127.0.0.1",
            port = portB
        )

        val channelA = WebSocketMessageChannel(tlsManager, port = portA)
        val channelB = WebSocketMessageChannel(tlsManager, port = portB)

        // 收集双方收到的消息
        val receivedByA = CopyOnWriteArrayList<String>()
        val receivedByB = CopyOnWriteArrayList<String>()

        try {
            log("步骤1: 启动 DeviceA WS server (port=$portA)")
            assertTrue(channelA.start(deviceAInfo, bindHost = "127.0.0.1"), "DeviceA server 应启动成功")
            log("步骤2: 启动 DeviceB WS server (port=$portB)")
            assertTrue(channelB.start(deviceBInfo, bindHost = "127.0.0.1"), "DeviceB server 应启动成功")

            val collectA = launch {
                channelA.receivedMessages.collect { msg ->
                    receivedByA.add(msg.content)
                    log("  DeviceA 收到: ${msg.content} (from=${msg.senderDevice.deviceName})")
                }
            }
            val collectB = launch {
                channelB.receivedMessages.collect { msg ->
                    receivedByB.add(msg.content)
                    log("  DeviceB 收到: ${msg.content} (from=${msg.senderDevice.deviceName})")
                }
            }

            delay(1000) // 等待双方 server 就绪

            // 2. 双端互连：A connectSession 到 B，B connectSession 到 A
            val lanDeviceA = LanDevice(
                deviceId = deviceAInfo.deviceId,
                deviceName = deviceAInfo.deviceName,
                deviceType = DeviceType.COMPUTER,
                ipAddress = deviceAInfo.ipAddress,
                port = portA,
                protocolVersion = "1.0",
                lastSeenTime = System.currentTimeMillis(),
                wsPort = portA
            )
            val lanDeviceB = LanDevice(
                deviceId = deviceBInfo.deviceId,
                deviceName = deviceBInfo.deviceName,
                deviceType = DeviceType.PHONE,
                ipAddress = deviceBInfo.ipAddress,
                port = portB,
                protocolVersion = "1.0",
                lastSeenTime = System.currentTimeMillis(),
                wsPort = portB
            )

            log("步骤3: DeviceA connectSession → DeviceB (127.0.0.1:$portB)")
            val connectA = channelA.connectSession(lanDeviceB)
            assertTrue(connectA.isSuccess, "A→B connectSession 应成功: ${connectA.exceptionOrNull()?.message}")
            log("  ✓ A→B 连接建立")

            log("步骤4: DeviceB connectSession → DeviceA (127.0.0.1:$portA)")
            val connectB = channelB.connectSession(lanDeviceA)
            assertTrue(connectB.isSuccess, "B→A connectSession 应成功: ${connectB.exceptionOrNull()?.message}")
            log("  ✓ B→A 连接建立")

            delay(500) // 等待双方 receive loop 就绪

            // 3. 双向发消息
            log("步骤5: DeviceA sendMessage → DeviceB")
            val sendA = channelA.sendMessage("A→B: hello from A", lanDeviceB)
            assertTrue(sendA.isSuccess, "A 发送应成功: ${sendA.exceptionOrNull()?.message}")
            log("  ✓ A→B 消息已发送")

            log("步骤6: DeviceB sendMessage → DeviceA")
            val sendB = channelB.sendMessage("B→A: reply from B", lanDeviceA)
            assertTrue(sendB.isSuccess, "B 发送应成功: ${sendB.exceptionOrNull()?.message}")
            log("  ✓ B→A 消息已发送")

            // 4. 等待消息送达
            delay(3000)

            // 5. 验证双向收发
            log("步骤7: 验证双向收发结果")
            log("  DeviceA 收到 ${receivedByA.size} 条消息")
            for (msg in receivedByA) log("    $msg")
            log("  DeviceB 收到 ${receivedByB.size} 条消息")
            for (msg in receivedByB) log("    $msg")

            assertTrue(receivedByA.isNotEmpty(), "DeviceA 应收到消息（B→A）")
            assertTrue(receivedByB.isNotEmpty(), "DeviceB 应收到消息（A→B）")

            // 验证消息内容正确（A 发的应被 B 收到，B 发的应被 A 收到）
            assertTrue(receivedByB.any { it == "A→B: hello from A" },
                "DeviceB 应收到 A 发送的内容 'A→B: hello from A'")
            assertTrue(receivedByA.any { it == "B→A: reply from B" },
                "DeviceA 应收到 B 发送的内容 'B→A: reply from B'")

            log("=== 双端互连双向消息测试全部通过! ===")

            collectA.cancel()
            collectB.cancel()
        } finally {
            channelA.stop()
            channelB.stop()
        }
    }

    /**
     * 测试9: 双端文件互传 + 网速测量
     * A→B 发 1MB，B→A 发 10MB，验证内容一致性（SHA-256）并记录传输速度。
     */
    @Test
    fun testBidirectionalFileTransferWithSpeed() = runBlocking {
        progressFile.appendText("\n=== 双端文件互传速度测试 ===\n")
        val httpPortA = 28301
        val httpPortB = 28302
        val receiveDirA = Files.createTempDirectory("lan-test-a").toFile()
        val receiveDirB = Files.createTempDirectory("lan-test-b").toFile()

        val serverA = HttpFileServer(preferredPort = httpPortA, tempDirectory = receiveDirA.absolutePath)
        val serverB = HttpFileServer(preferredPort = httpPortB, tempDirectory = receiveDirB.absolutePath)
        val clientA = HttpFileClient()
        val clientB = HttpFileClient()

        serverA.setLocalRegisterInfo(LocalSendRegisterDto(
            alias = "TestDeviceA", deviceId = "test-a", port = httpPortA, wsPort = 0, deviceType = "desktop", version = "1.0"
        ))
        serverB.setLocalRegisterInfo(LocalSendRegisterDto(
            alias = "TestDeviceB", deviceId = "test-b", port = httpPortB, wsPort = 0, deviceType = "mobile", version = "1.0"
        ))

        val file1MB = File(receiveDirA, "test_1mb.bin").apply {
            writeBytes(ByteArray(1 * 1024 * 1024) { (it % 256).toByte() })
        }
        val file10MB = File(receiveDirB, "test_10mb.bin").apply {
            writeBytes(ByteArray(10 * 1024 * 1024) { (it % 256).toByte() })
        }

        try {
            log("步骤1: 启动 HTTP server A (port=$httpPortA) 和 B (port=$httpPortB)")
            assertTrue(serverA.start(bindHost = "127.0.0.1"), "ServerA 应启动成功")
            assertTrue(serverB.start(bindHost = "127.0.0.1"), "ServerB 应启动成功")
            delay(500)

            // === A → B (1MB) ===
            log("步骤2: A→B 发送 1MB 文件")
            val progressAtoB = CopyOnWriteArrayList<TransferProgress>()
            val collectA = launch { clientA.sendProgress.collect { progressAtoB.add(it) } }

            val shaA = file1MB.inputStream().use {
                java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes())
            }
            val sessionIdAB = UUID.randomUUID().toString()
            // 直接预授权，跳过 transfer/request 流程（sendFile 不走 request 端点）
            serverB.acceptTransfer(sessionIdAB)
            val elapsedAB = measureTimeMillis {
                val ok = clientA.sendFile("http://127.0.0.1:$httpPortB", sessionIdAB, file1MB)
                assertTrue(ok, "A→B sendFile 应成功")
            }
            delay(500) // 等待 server 写盘

            val receivedB = File(receiveDirB, "lan-transfer").listFiles()?.firstOrNull { it.name.contains("test_1mb") }
            assertNotNull(receivedB, "B 应收到 1MB 文件 (looked in ${File(receiveDirB, "lan-transfer").absolutePath})")
            val shaB = receivedB.inputStream().use {
                java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes())
            }
            assertTrue(shaA.contentEquals(shaB), "A→B 文件内容应一致 (SHA-256)")

            val speedAB = file1MB.length() * 1000L / elapsedAB
            val lastProgressAB = progressAtoB.lastOrNull()
            log("✓ A→B  1MB: ${file1MB.length()} bytes in ${elapsedAB}ms = ${speedAB / 1024} KB/s (progress events: ${progressAtoB.size})")
            if (lastProgressAB != null) {
                log("  最后进度: ${lastProgressAB.percentage}% speed=${lastProgressAB.speed / 1024} KB/s remaining=${lastProgressAB.remainingTime}ms")
            }

            // === B → A (10MB) ===
            log("步骤3: B→A 发送 10MB 文件")
            val progressBtoA = CopyOnWriteArrayList<TransferProgress>()
            val collectB = launch { clientB.sendProgress.collect { progressBtoA.add(it) } }

            val shaB10 = file10MB.inputStream().use {
                java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes())
            }
            val sessionIdBA = UUID.randomUUID().toString()
            serverA.acceptTransfer(sessionIdBA)
            val elapsedBA = measureTimeMillis {
                val ok = clientB.sendFile("http://127.0.0.1:$httpPortA", sessionIdBA, file10MB)
                assertTrue(ok, "B→A sendFile 应成功")
            }
            delay(500)

            val receivedA = File(receiveDirA, "lan-transfer").listFiles()?.firstOrNull { it.name.contains("test_10mb") }
            assertNotNull(receivedA, "A 应收到 10MB 文件 (looked in ${File(receiveDirA, "lan-transfer").absolutePath})")
            val shaA10 = receivedA.inputStream().use {
                java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes())
            }
            assertTrue(shaB10.contentEquals(shaA10), "B→A 文件内容应一致 (SHA-256)")

            val speedBA = file10MB.length() * 1000L / elapsedBA
            val lastProgressBA = progressBtoA.lastOrNull()
            log("✓ B→A 10MB: ${file10MB.length()} bytes in ${elapsedBA}ms = ${speedBA / 1024} KB/s (progress events: ${progressBtoA.size})")
            if (lastProgressBA != null) {
                log("  最后进度: ${lastProgressBA.percentage}% speed=${lastProgressBA.speed / 1024} KB/s remaining=${lastProgressBA.remainingTime}ms")
            }

            log("=== 文件传输速度测试完成 ===")
            log("A→B  1MB: ${elapsedAB}ms  avg ${speedAB / 1024} KB/s")
            log("B→A 10MB: ${elapsedBA}ms  avg ${speedBA / 1024} KB/s")

            collectA.cancel(); collectB.cancel()
        } finally {
            clientA.close(); clientB.close()
            serverA.stop(); serverB.stop()
            file1MB.delete(); file10MB.delete()
            receiveDirA.deleteRecursively(); receiveDirB.deleteRecursively()
        }
    }

    /**
     * 测试10: 完整的「传输请求 → 接受 → 发送文件」端到端流程回归。
     * 对应修复点：客户端 sendTransferRequest 必须发送服务端期望的 FileTransferRequest 结构，
     * 且收发双方使用同一 sessionId，否则请求失败或写盘被 Forbidden。
     */
    @Test
    fun testTransferRequestAndFileFlow() = runBlocking {
        progressFile.appendText("\n=== 传输请求端到端流程测试 ===\n")
        val httpPortB = 28303
        val receiveDirB = Files.createTempDirectory("lan-test-req-b").toFile()
        val sourceDir = Files.createTempDirectory("lan-test-req-src").toFile()
        val serverB = HttpFileServer(preferredPort = httpPortB, tempDirectory = receiveDirB.absolutePath)
        val clientA = HttpFileClient()

        serverB.setLocalRegisterInfo(LocalSendRegisterDto(
            alias = "TestDeviceB", deviceId = "test-b", port = httpPortB, wsPort = 0, deviceType = "mobile", version = "1.0"
        ))

        val srcFile = File(sourceDir, "req_test.bin").apply {
            writeBytes(ByteArray(512 * 1024) { (it % 256).toByte() })
        }
        val shaSrc = srcFile.inputStream().use {
            java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes())
        }

        try {
            log("步骤1: 启动 HTTP server B (port=$httpPortB)")
            assertTrue(serverB.start(bindHost = "127.0.0.1"), "ServerB 应启动成功")
            delay(300)

            // B 端：收到传输请求即自动接受（模拟无 PIN 的聊天自动接收）
            val acceptJob = launch {
                serverB.receiveRequests.collect { transfer ->
                    log("  B 收到传输请求: ${transfer.fileName} sessionId=${transfer.sessionId.take(8)}")
                    serverB.acceptTransfer(transfer.sessionId)
                }
            }
            delay(200)

            log("步骤2: A 发送传输请求（新结构 + 统一 sessionId）")
            val sessionId = UUID.randomUUID().toString()
            val sourceDevice = DeviceInfo(
                deviceId = "test-a", deviceName = "DeviceA", deviceType = "desktop",
                ipAddress = "127.0.0.1", port = 28304
            )
            val status = clientA.sendTransferRequest(
                targetAddress = "http://127.0.0.1:$httpPortB",
                sessionId = sessionId,
                fileName = srcFile.name,
                fileSize = srcFile.length(),
                sourceDevice = sourceDevice
            )
            assertEquals(TransferStatus.ACCEPTED, status, "传输请求应被接受（修复前会因结构不匹配失败）")
            log("  ✓ 传输请求已被接受")

            log("步骤3: A 使用同一 sessionId 发送文件")
            val ok = clientA.sendFile("http://127.0.0.1:$httpPortB", sessionId, srcFile)
            assertTrue(ok, "sendFile 应成功（sessionId 一致才不会被 Forbidden）")
            delay(500)

            val receivedB = File(receiveDirB, "lan-transfer").listFiles()
                ?.firstOrNull { it.name.contains("req_test") }
            assertNotNull(receivedB, "B 应收到文件")
            val shaB = receivedB.inputStream().use {
                java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes())
            }
            assertTrue(shaSrc.contentEquals(shaB), "收到文件内容应与源一致 (SHA-256)")
            log("=== 传输请求端到端流程测试通过! ===")

            acceptJob.cancel()
        } finally {
            clientA.close()
            serverB.stop()
            srcFile.delete()
            receiveDirB.deleteRecursively()
            sourceDir.deleteRecursively()
        }
    }

    /**
     * 测试10b: 接收落盘 + 移动到目标目录端到端。
     * 对应修复点：接收方需将临时文件移动到「可写目录」并得到可读路径，
     * 否则聊天气泡拿不到 localPath 会一直停留在 0% / 无法预览。
     */
    @Test
    fun testReceivedFileMovedToWritableDir() = runBlocking {
        progressFile.appendText("\n=== 接收落盘移动测试 ===\n")
        val httpPortB = 28305
        val tempDirB = Files.createTempDirectory("lan-recv-tmp").toFile()
        // 目标目录：模拟应用私有可写目录（java.io.tmpdir 子目录）
        val destDir = File(System.getProperty("java.io.tmpdir"), "FileObserversReceivedTest_${UUID.randomUUID()}")
        val sourceDir = Files.createTempDirectory("lan-recv-src").toFile()
        val serverB = HttpFileServer(preferredPort = httpPortB, tempDirectory = tempDirB.absolutePath)
        val clientA = HttpFileClient()
        serverB.setLocalRegisterInfo(LocalSendRegisterDto(
            alias = "B", deviceId = "test-b", port = httpPortB, wsPort = 0, deviceType = "mobile", version = "1.0"
        ))

        val img = File(sourceDir, "photo.png").apply {
            writeBytes(ByteArray(300 * 1024) { (it % 256).toByte() })
        }
        val shaSrc = img.inputStream().use {
            java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes())
        }

        try {
            assertTrue(serverB.start(bindHost = "127.0.0.1"), "ServerB 应启动")
            delay(300)
            val acceptJob = launch { serverB.receiveRequests.collect { serverB.acceptTransfer(it.sessionId) } }
            delay(200)

            val sessionId = UUID.randomUUID().toString()
            val src = DeviceInfo("test-a", "A", "desktop", "127.0.0.1", 28306)
            assertEquals(TransferStatus.ACCEPTED,
                clientA.sendTransferRequest("http://127.0.0.1:$httpPortB", sessionId, img.name, img.length(), src))
            assertTrue(clientA.sendFile("http://127.0.0.1:$httpPortB", sessionId, img), "sendFile 应成功")
            delay(500)

            // 模拟 handleTransferComplete：移动到可写目标目录并校验可读
            val moved = serverB.moveFileToDestination(sessionId, img.name, destDir.absolutePath)
            assertTrue(moved.isSuccess, "移动到目标目录应成功：${moved.exceptionOrNull()?.message}")
            val dest = moved.getOrNull()
            assertNotNull(dest, "应返回目标文件路径")
            assertTrue(dest.exists() && dest.canRead(), "目标文件应存在且可读（供预览）")
            val shaDest = dest.inputStream().use {
                java.security.MessageDigest.getInstance("SHA-256").digest(it.readBytes())
            }
            assertTrue(shaSrc.contentEquals(shaDest), "落盘文件内容应与源一致 (SHA-256)")
            log("✓ 接收落盘移动测试通过：${dest.absolutePath}")

            acceptJob.cancel()
        } finally {
            clientA.close()
            serverB.stop()
            img.delete()
            tempDirB.deleteRecursively()
            destDir.deleteRecursively()
            sourceDir.deleteRecursively()
        }
    }

    /**
     * 测试10c: 小文件（图片）完成事件不能被漏掉。
     * 根因回归：接收端此前用「每次单独订阅」热流 transferProgress 等待 100%，
     * 小文件瞬间完成时订阅太晚会错过 100% → 落盘不触发 → 气泡一直 0%。
     * 修复：由「常驻」收集器（在传输开始前就订阅）检测完成。此测试用常驻订阅者
     * 验证小文件也能稳定收到 100% 事件。
     */
    @Test
    fun testSmallFileCompletionEventNotMissed() = runBlocking {
        progressFile.appendText("\n=== 小文件完成事件回归测试 ===\n")
        repeat(5) { round ->
            val httpPortB = 28310 + round
            val tempDirB = Files.createTempDirectory("lan-small-tmp").toFile()
            val sourceDir = Files.createTempDirectory("lan-small-src").toFile()
            val serverB = HttpFileServer(preferredPort = httpPortB, tempDirectory = tempDirB.absolutePath)
            val clientA = HttpFileClient()
            serverB.setLocalRegisterInfo(LocalSendRegisterDto(
                alias = "B", deviceId = "test-b", port = httpPortB, wsPort = 0, deviceType = "mobile", version = "1.0"
            ))
            // 很小的图片（8KB，单块瞬间完成，最容易触发漏事件竞态）
            val img = File(sourceDir, "small_$round.png").apply {
                writeBytes(ByteArray(8 * 1024) { (it % 256).toByte() })
            }
            try {
                assertTrue(serverB.start(bindHost = "127.0.0.1"), "ServerB 应启动")
                delay(200)

                // 常驻订阅者：在传输开始前订阅（模拟 startTransportServers 的收集器）
                val seen = CopyOnWriteArrayList<Int>()
                val collectJob = launch { serverB.transferProgress.collect { seen.add(it.percentage) } }
                val acceptJob = launch { serverB.receiveRequests.collect { serverB.acceptTransfer(it.sessionId) } }
                delay(200)

                val sessionId = UUID.randomUUID().toString()
                val src = DeviceInfo("test-a", "A", "desktop", "127.0.0.1", 28399)
                assertEquals(TransferStatus.ACCEPTED,
                    clientA.sendTransferRequest("http://127.0.0.1:$httpPortB", sessionId, img.name, img.length(), src))
                assertTrue(clientA.sendFile("http://127.0.0.1:$httpPortB", sessionId, img), "sendFile 应成功")
                delay(600)

                assertTrue(seen.contains(100),
                    "第 ${round + 1} 轮：常驻订阅者必须收到 100% 完成事件（否则接收端卡 0%）；实际=$seen")
                collectJob.cancel(); acceptJob.cancel()
            } finally {
                clientA.close(); serverB.stop()
                img.delete(); tempDirB.deleteRecursively(); sourceDir.deleteRecursively()
            }
        }
        log("=== 小文件完成事件回归测试通过（5 轮）===")
    }

    /**
     * 测试11: 多轮双向消息互发稳定性。
     * 对应修复点：多轮互发时会话失效/并发重连导致丢消息或异常。
     * 交替发送多轮，验证每条消息都被对端正确收到。
     */
    @Test
    fun testMultiRoundMessaging() = runBlocking {
        progressFile.appendText("\n=== 多轮双向消息稳定性测试 ===\n")
        val portA = 28121
        val portB = 28122
        val tlsManager = TlsCertificateManager()

        val deviceAInfo = DeviceInfo("device-mA", "DeviceA", "desktop", "127.0.0.1", portA)
        val deviceBInfo = DeviceInfo("device-mB", "DeviceB", "mobile", "127.0.0.1", portB)
        val channelA = WebSocketMessageChannel(tlsManager, port = portA)
        val channelB = WebSocketMessageChannel(tlsManager, port = portB)

        val receivedByA = CopyOnWriteArrayList<String>()
        val receivedByB = CopyOnWriteArrayList<String>()

        try {
            assertTrue(channelA.start(deviceAInfo, bindHost = "127.0.0.1"), "A server 应启动")
            assertTrue(channelB.start(deviceBInfo, bindHost = "127.0.0.1"), "B server 应启动")

            val collectA = launch { channelA.receivedMessages.collect { receivedByA.add(it.content) } }
            val collectB = launch { channelB.receivedMessages.collect { receivedByB.add(it.content) } }
            delay(1000)

            val lanDeviceA = LanDevice("device-mA", "DeviceA", DeviceType.COMPUTER, "127.0.0.1", portA, protocolVersion = "1.0", lastSeenTime = System.currentTimeMillis(), wsPort = portA)
            val lanDeviceB = LanDevice("device-mB", "DeviceB", DeviceType.PHONE, "127.0.0.1", portB, protocolVersion = "1.0", lastSeenTime = System.currentTimeMillis(), wsPort = portB)

            assertTrue(channelA.connectSession(lanDeviceB).isSuccess, "A→B 连接应成功")
            assertTrue(channelB.connectSession(lanDeviceA).isSuccess, "B→A 连接应成功")
            delay(500)

            val rounds = 8
            log("步骤: 交替发送 $rounds 轮消息")
            for (i in 1..rounds) {
                val sa = channelA.sendMessage("A->B #$i", lanDeviceB)
                assertTrue(sa.isSuccess, "第 $i 轮 A→B 发送应成功: ${sa.exceptionOrNull()?.message}")
                val sb = channelB.sendMessage("B->A #$i", lanDeviceA)
                assertTrue(sb.isSuccess, "第 $i 轮 B→A 发送应成功: ${sb.exceptionOrNull()?.message}")
                delay(150)
            }

            delay(3000)
            log("  DeviceA 收到 ${receivedByA.size} 条, DeviceB 收到 ${receivedByB.size} 条")

            for (i in 1..rounds) {
                assertTrue(receivedByB.any { it == "A->B #$i" }, "B 应收到 'A->B #$i'")
                assertTrue(receivedByA.any { it == "B->A #$i" }, "A 应收到 'B->A #$i'")
            }
            log("=== 多轮双向消息稳定性测试通过! ($rounds 轮全部送达) ===")

            collectA.cancel(); collectB.cancel()
        } finally {
            channelA.stop(); channelB.stop()
        }
    }

    /**
     * 测试12: 消息与文件互发穿插稳定性。
     * 模拟真实使用：发消息 → 发文件 → 发消息 → 发文件，双向交替，验证均成功。
     */
    @Test
    fun testMessageAndFileInterleaved() = runBlocking<Unit> {
        progressFile.appendText("\n=== 消息与文件穿插互发测试 ===\n")
        val portA = 28131
        val portB = 28132
        val httpPortA = 28331
        val httpPortB = 28332
        val tlsManager = TlsCertificateManager()

        val receiveDirA = Files.createTempDirectory("lan-mix-a").toFile()
        val receiveDirB = Files.createTempDirectory("lan-mix-b").toFile()

        val deviceAInfo = DeviceInfo("device-xA", "DeviceA", "desktop", "127.0.0.1", portA)
        val deviceBInfo = DeviceInfo("device-xB", "DeviceB", "mobile", "127.0.0.1", portB)
        val channelA = WebSocketMessageChannel(tlsManager, port = portA)
        val channelB = WebSocketMessageChannel(tlsManager, port = portB)
        val serverA = HttpFileServer(preferredPort = httpPortA, tempDirectory = receiveDirA.absolutePath)
        val serverB = HttpFileServer(preferredPort = httpPortB, tempDirectory = receiveDirB.absolutePath)
        val clientA = HttpFileClient()
        val clientB = HttpFileClient()

        serverA.setLocalRegisterInfo(LocalSendRegisterDto(alias = "A", deviceId = "device-xA", port = httpPortA, wsPort = portA, deviceType = "desktop", version = "1.0"))
        serverB.setLocalRegisterInfo(LocalSendRegisterDto(alias = "B", deviceId = "device-xB", port = httpPortB, wsPort = portB, deviceType = "mobile", version = "1.0"))

        val receivedByA = CopyOnWriteArrayList<String>()
        val receivedByB = CopyOnWriteArrayList<String>()

        try {
            assertTrue(channelA.start(deviceAInfo, bindHost = "127.0.0.1"))
            assertTrue(channelB.start(deviceBInfo, bindHost = "127.0.0.1"))
            assertTrue(serverA.start(bindHost = "127.0.0.1"))
            assertTrue(serverB.start(bindHost = "127.0.0.1"))

            val collectA = launch { channelA.receivedMessages.collect { receivedByA.add(it.content) } }
            val collectB = launch { channelB.receivedMessages.collect { receivedByB.add(it.content) } }
            // 双方自动接受文件
            val acceptA = launch { serverA.receiveRequests.collect { serverA.acceptTransfer(it.sessionId) } }
            val acceptB = launch { serverB.receiveRequests.collect { serverB.acceptTransfer(it.sessionId) } }
            delay(1000)

            val lanDeviceA = LanDevice("device-xA", "DeviceA", DeviceType.COMPUTER, "127.0.0.1", portA, protocolVersion = "1.0", lastSeenTime = System.currentTimeMillis(), wsPort = portA)
            val lanDeviceB = LanDevice("device-xB", "DeviceB", DeviceType.PHONE, "127.0.0.1", portB, protocolVersion = "1.0", lastSeenTime = System.currentTimeMillis(), wsPort = portB)
            assertTrue(channelA.connectSession(lanDeviceB).isSuccess)
            assertTrue(channelB.connectSession(lanDeviceA).isSuccess)
            delay(500)

            val srcDir = Files.createTempDirectory("lan-mix-src").toFile()

            suspend fun sendFileFromA(name: String, bytes: Int) {
                val f = File(srcDir, name).apply { writeBytes(ByteArray(bytes) { (it % 256).toByte() }) }
                val sid = UUID.randomUUID().toString()
                assertEquals(TransferStatus.ACCEPTED,
                    clientA.sendTransferRequest("http://127.0.0.1:$httpPortB", sid, f.name, f.length(),
                        DeviceInfo("device-xA", "DeviceA", "desktop", "127.0.0.1", httpPortA)),
                    "A→B 文件请求应被接受 ($name)")
                assertTrue(clientA.sendFile("http://127.0.0.1:$httpPortB", sid, f), "A→B sendFile 应成功 ($name)")
            }
            suspend fun sendFileFromB(name: String, bytes: Int) {
                val f = File(srcDir, name).apply { writeBytes(ByteArray(bytes) { (it % 256).toByte() }) }
                val sid = UUID.randomUUID().toString()
                assertEquals(TransferStatus.ACCEPTED,
                    clientB.sendTransferRequest("http://127.0.0.1:$httpPortA", sid, f.name, f.length(),
                        DeviceInfo("device-xB", "DeviceB", "mobile", "127.0.0.1", httpPortB)),
                    "B→A 文件请求应被接受 ($name)")
                assertTrue(clientB.sendFile("http://127.0.0.1:$httpPortA", sid, f), "B→A sendFile 应成功 ($name)")
            }

            log("步骤: 消息/文件穿插互发 3 轮")
            for (i in 1..3) {
                assertTrue(channelA.sendMessage("A->B msg#$i", lanDeviceB).isSuccess, "A→B 消息#$i")
                sendFileFromA("a2b_$i.bin", 256 * 1024)
                assertTrue(channelB.sendMessage("B->A msg#$i", lanDeviceA).isSuccess, "B→A 消息#$i")
                sendFileFromB("b2a_$i.bin", 256 * 1024)
                delay(200)
            }

            delay(3000)

            // 验证消息
            for (i in 1..3) {
                assertTrue(receivedByB.any { it == "A->B msg#$i" }, "B 应收到 'A->B msg#$i'")
                assertTrue(receivedByA.any { it == "B->A msg#$i" }, "A 应收到 'B->A msg#$i'")
            }
            // 验证文件
            for (i in 1..3) {
                val fb = File(receiveDirB, "lan-transfer").listFiles()?.firstOrNull { it.name.contains("a2b_$i") }
                assertNotNull(fb, "B 应收到文件 a2b_$i.bin")
                val fa = File(receiveDirA, "lan-transfer").listFiles()?.firstOrNull { it.name.contains("b2a_$i") }
                assertNotNull(fa, "A 应收到文件 b2a_$i.bin")
            }
            log("=== 消息与文件穿插互发测试通过! ===")

            collectA.cancel(); collectB.cancel(); acceptA.cancel(); acceptB.cancel()
            srcDir.deleteRecursively()
        } finally {
            clientA.close(); clientB.close()
            channelA.stop(); channelB.stop()
            serverA.stop(); serverB.stop()
            receiveDirA.deleteRecursively(); receiveDirB.deleteRecursively()
        }
    }
}
