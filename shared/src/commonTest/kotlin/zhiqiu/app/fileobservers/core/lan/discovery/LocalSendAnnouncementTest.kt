package zhiqiu.app.fileobservers.core.lan.discovery

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import zhiqiu.app.fileobservers.domain.model.DeviceType

class LocalSendAnnouncementTest {

    private val validJson = """
        {
            "appProtocol": "fileobserver-lan-1",
            "deviceId": "abc123",
            "deviceName": "My Phone",
            "deviceType": "mobile",
            "httpPort": 53417,
            "wsPort": 53418,
            "protocol": "http",
            "timestamp": 123
        }
    """.trimIndent()

    @Test
    fun `fromJson 解析合法公告`() {
        val ann = LocalSendAnnouncement.fromJson(validJson)
        assertNotNull(ann)
        assertEquals("abc123", ann?.deviceId)
        assertEquals("My Phone", ann?.deviceName)
        assertEquals(53417, ann?.httpPort)
        assertEquals(DiscoveryConfig.PROTOCOL_VERSION, ann?.appProtocol)
    }

    @Test
    fun `fromJson 容忍未知字段`() {
        val json = """{"appProtocol":"fileobserver-lan-1","deviceId":"fp1","unknownField":123,"extra":"x"}"""
        val ann = LocalSendAnnouncement.fromJson(json)
        assertNotNull(ann)
        assertEquals("fp1", ann?.deviceId)
    }

    @Test
    fun `fromJson 协议不匹配应返回 null`() {
        val json = """{"appProtocol":"other","deviceId":"fp2"}"""
        assertNull(LocalSendAnnouncement.fromJson(json))
    }

    @Test
    fun `fromJson 缺少 deviceId 应返回 null`() {
        val json = """{"appProtocol":"fileobserver-lan-1","deviceName":"no-id"}"""
        assertNull(LocalSendAnnouncement.fromJson(json))
    }

    @Test
    fun `fromJson 非法 JSON 应返回 null`() {
        assertNull(LocalSendAnnouncement.fromJson("not a json"))
    }

    @Test
    fun `toLanDevice 使用 alias 作为设备名`() {
        val ann = LocalSendAnnouncement.fromJson(validJson)!!
        val device = ann.toLanDevice("192.168.1.10")
        assertEquals("My Phone", device.deviceName)
        assertEquals("192.168.1.10", device.ipAddress)
        assertEquals(DeviceType.PHONE, device.deviceType)
        assertEquals("abc123", device.deviceId)
        assertEquals(53417, device.port)
        assertEquals("http", device.protocol)
    }

    @Test
    fun `toLanDevice deviceName 为空时生成默认网名`() {
        val json = """{"appProtocol":"fileobserver-lan-1","deviceId":"fpX","deviceType":"desktop","deviceName":""}"""
        val device = LocalSendAnnouncement.fromJson(json)!!.toLanDevice("10.0.0.5")
        assertTrue(device.deviceName.contains("电脑"))
        assertTrue(device.deviceName.contains(DefaultNicknames.ALL.first()) ||
            DefaultNicknames.ALL.any { device.deviceName.startsWith(it) })
    }

    @Test
    fun `stableNickname 同一指纹稳定`() {
        val a = DefaultNicknames.stableNickname("fingerprint-xyz")
        val b = DefaultNicknames.stableNickname("fingerprint-xyz")
        assertEquals(a, b)
    }

    @Test
    fun `deviceTypeFromLocalSend 映射`() {
        assertEquals(DeviceType.PHONE, DeviceType.fromLocalSend("mobile"))
        assertEquals(DeviceType.DESKTOP, DeviceType.fromLocalSend("desktop"))
        assertEquals(DeviceType.COMPUTER, DeviceType.fromLocalSend("web"))
        assertEquals(DeviceType.COMPUTER, DeviceType.fromLocalSend("server"))
        assertEquals(DeviceType.COMPUTER, DeviceType.fromLocalSend(null))
    }
}

// 小工具：避免在断言表达式中写 ?.let 造成的可读性问题
private fun assertNotNull(value: LocalSendAnnouncement?) {
    assertTrue(value != null, "期望非 null，实际为 null")
}
