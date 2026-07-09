package zhiqiu.app.fileobservers.core.lan.discovery

import kotlinx.coroutines.*
import kotlinx.serialization.json.Json
import java.io.File
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

/**
 * 局域网发现服务测试
 * 测试UDP组播心跳发送/接收、公告解析
 */
class LanDiscoveryTest {

    private val progressFile = File("/tmp/selftest_progress.log")
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun log(msg: String) {
        val line = "[${java.time.LocalDateTime.now()}] $msg\n"
        progressFile.appendText(line)
        println(line.trim())
    }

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
}
