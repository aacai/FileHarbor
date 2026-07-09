package zhiqiu.app.fileobservers.core.lan.discovery

import kotlin.AutoCloseable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.domain.model.LanDevice
import java.net.DatagramPacket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.SocketException
import java.util.concurrent.ConcurrentHashMap

/**
 * 本 App 专用局域网发现，参考 LocalSend 两阶段模型：
 *
 * 1. UDP 组播/广播心跳（53416）
 * 2. 收到对端心跳后，由应用层 HTTP `/fo/lan/pair` 反向登记
 * 3. UDP 失败时，子网 HTTP 扫描兜底
 */
class LocalSendDiscovery : LanDiscovery {

    private var socket: MulticastSocket? = null
    private var listenJob: Job? = null
    private var announceJob: Job? = null
    private var subnetScanJob: Job? = null
    private var running = false
    /** Android 组播锁（防止系统丢弃组播包），非 Android 为 null。 */
    private var multicastLock: AutoCloseable? = null

    private val _devices = MutableStateFlow<List<LanDevice>>(emptyList())
    override val devices: kotlinx.coroutines.flow.StateFlow<List<LanDevice>> = _devices.asStateFlow()

    private val _errors = MutableStateFlow<String?>(null)
    override val errors: kotlinx.coroutines.flow.StateFlow<String?> = _errors.asStateFlow()

    private val deviceMap = mutableMapOf<String, LanDevice>()
    private val deviceMutex = Mutex()

    // 本机公告内容
    private var localDeviceId: String = ""
    private var localAnnouncement: LocalSendAnnouncement? = null
    /** 当前选用的局域网网卡 */
    private var lanInterface: LanNetworkUtil.LanInterface? = null
    /** 子网广播地址 */
    private var broadcastAddress: InetAddress? = null

    /** 收到 UDP 心跳后，由 ViewModel 发起 HTTP pair 反向登记 */
    private var peerAnnounceHandler: (suspend (LanDevice) -> Unit)? = null

    /** 子网扫描时对每个 IP 的 HTTP 探测 */
    private var subnetProbeHandler: (suspend (String) -> LanDevice?)? = null

    /** 避免对同一设备频繁 pair */
    private val lastPairReplyMs = ConcurrentHashMap<String, Long>()
    private val pairReplyCooldownMs = 10_000L

    override fun setPeerAnnounceHandler(handler: (suspend (LanDevice) -> Unit)?) {
        peerAnnounceHandler = handler
    }

    override fun setSubnetProbeHandler(handler: (suspend (String) -> LanDevice?)?) {
        subnetProbeHandler = handler
    }

    override fun setLocalInfo(
        deviceId: String,
        alias: String,
        port: Int,
        deviceType: String,
        protocol: String
    ) {
        localDeviceId = deviceId
        localAnnouncement = buildLocalAnnouncement(
            deviceId = deviceId,
            alias = alias,
            port = port,
            deviceType = deviceType,
            protocol = protocol
        )
    }

    override suspend fun upsertDevice(device: LanDevice) {
        if (localDeviceId.isNotBlank() && device.deviceId == localDeviceId) return
        deviceMutex.withLock {
            // 去重：同一 deviceId 直接更新；同一 IP 不同 deviceId 用新的覆盖旧的
            val existingByIp = deviceMap.values.find { it.ipAddress == device.ipAddress && it.deviceId != device.deviceId }
            if (existingByIp != null) {
                deviceMap.remove(existingByIp.deviceId)
                AppLogger.logger.d(tag = "LanDiscovery") {
                    "upsertDevice: 同一IP替换旧设备 ip=${device.ipAddress} oldId=${existingByIp.deviceId.take(8)} newId=${device.deviceId.take(8)}"
                }
            }
            deviceMap[device.deviceId] = device
            _devices.value = deviceMap.values.toList()
        }
        AppLogger.logger.i(tag = "LanDiscovery") {
            "upsertDevice: name=${device.deviceName} ip=${device.ipAddress} port=${device.port}"
        }
    }

    override fun start(scope: CoroutineScope): Boolean {
        // Task 5: 修复socket存在但未运行的情况
        if (socket != null && running && listenJob?.isActive == true && announceJob?.isActive == true) {
            AppLogger.logger.i(tag = "LanDiscovery") {
                "start: UDP已运行，跳过重启 socket=${socket?.isBound} running=$running listenJob=${listenJob?.isActive} announceJob=${announceJob?.isActive}"
            }
            return true
        }
        AppLogger.logger.i(tag = "LanDiscovery") {
            "start: 启动组播发现 group=${DiscoveryConfig.MULTICAST_ADDRESS} port=${DiscoveryConfig.UDP_PORT} socket=${socket != null} running=$running"
        }
        return try {
            // 必须先拿 MulticastLock，再 joinGroup
            multicastLock = acquireMulticastLock()

            val group = InetAddress.getByName(DiscoveryConfig.MULTICAST_ADDRESS)
            val lan = LanNetworkUtil.pickLanInterface()
            lanInterface = lan
            if (lan == null) {
                AppLogger.logger.w(tag = "LanDiscovery") { "start: 未找到可用 Wi‑Fi/局域网网卡" }
            } else {
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "start: 网卡=${lan.networkInterface.name} ip=${lan.ipv4.hostAddress} broadcast=${lan.broadcast?.hostAddress}"
                }
            }
            // 正确顺序：先建 unbound socket → 设 SO_REUSEADDR → 绑到 Wi‑Fi IP → joinGroup
            val ms = MulticastSocket(null).apply {
                reuseAddress = true
                soTimeout = 1000
                setBroadcast(true)
            }
            val bindAddr = if (lan != null) {
                InetSocketAddress(lan.ipv4, DiscoveryConfig.UDP_PORT)
            } else {
                InetSocketAddress(DiscoveryConfig.UDP_PORT)
            }
            ms.bind(bindAddr)
            val ipFromCm = getLocalLanIpv4()
            broadcastAddress = when {
                lan?.broadcast != null -> lan.broadcast
                ipFromCm != null -> LanNetworkUtil.subnetBroadcast(ipFromCm)
                lan != null -> LanNetworkUtil.subnetBroadcast(lan.ipv4.hostAddress.orEmpty())
                else -> pickBroadcastAddress(lan?.networkInterface)
            }
            ms.timeToLive = 1
            AppLogger.logger.i(tag = "LanDiscovery") {
                "start: UDP bind=$bindAddr broadcast=$broadcastAddress"
            }
            if (lan != null) {
                try {
                    ms.networkInterface = lan.networkInterface
                    ms.joinGroup(InetSocketAddress(group, DiscoveryConfig.UDP_PORT), lan.networkInterface)
                    AppLogger.logger.i(tag = "LanDiscovery") {
                        "start: 已加入组播组 via ${lan.networkInterface.name}"
                    }
                } catch (e: Exception) {
                    AppLogger.logger.w(tag = "LanDiscovery") {
                        "start: 指定网卡加入组播失败(${e.message})，回退默认 joinGroup"
                    }
                    ms.joinGroup(group)
                }
            } else {
                AppLogger.logger.w(tag = "LanDiscovery") { "start: 未找到合适的网卡，使用默认 joinGroup" }
                ms.joinGroup(group)
            }
            socket = ms
            running = true

            // Task 5: 添加启动日志
            AppLogger.logger.i(tag = "LanDiscovery") {
                "start: 启动 listenJob 和 announceJob"
            }
            listenJob = scope.launch(Dispatchers.IO) { listenLoop(ms) }
            announceJob = scope.launch(Dispatchers.IO) { announceLoop(ms, group) }
            subnetScanJob = scope.launch(Dispatchers.IO) { subnetScanLoop() }
            // 启动时连发 3 包，加快首屏发现
            scope.launch(Dispatchers.IO) {
                repeat(3) {
                    if (!running) return@launch
                    sendAnnounceOnce(ms, group)
                    delay(250)
                }
            }
            AppLogger.logger.i(tag = "LanDiscovery") {
                "start: 监听/公告/HTTP扫描已启动 multicast=${DiscoveryConfig.MULTICAST_ADDRESS}:${DiscoveryConfig.UDP_PORT} broadcast=$broadcastAddress listenJob=${listenJob?.isActive} announceJob=${announceJob?.isActive}"
            }
            true
        } catch (e: SocketException) {
            releaseMulticastLockQuietly()
            val msg = "无法启动局域网发现（组播端口 ${DiscoveryConfig.UDP_PORT}）：${e.message}"
            _errors.value = msg
            AppLogger.logger.e(tag = "LanDiscovery") { msg }
            false
        } catch (e: Exception) {
            releaseMulticastLockQuietly()
            val msg = "无法加入组播组 ${DiscoveryConfig.MULTICAST_ADDRESS}：${e.message}"
            _errors.value = msg
            AppLogger.logger.e(tag = "LanDiscovery") { msg }
            false
        }
    }

    private fun pickBroadcastAddress(netIf: NetworkInterface?): InetAddress {
        return runCatching {
            netIf?.interfaceAddresses
                ?.firstOrNull { ia -> ia.address is Inet4Address && !ia.address.isLoopbackAddress }
                ?.broadcast
                ?: InetAddress.getByName("255.255.255.255")
        }.getOrElse { InetAddress.getByName("255.255.255.255") }
    }

    private suspend fun listenLoop(socket: MulticastSocket) {
        val buffer = ByteArray(8192)
        AppLogger.logger.i(tag = "LanDiscovery") { "listenLoop: 开始监听 port=${DiscoveryConfig.UDP_PORT} (buffer=${buffer.size})" }
        while (running && socket.isBound) {
            try {
                val packet = DatagramPacket(buffer, buffer.size)
                socket.receive(packet)
                val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                val sourceIp = packet.address?.hostAddress ?: continue
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "listenLoop: 收到UDP包 from=$sourceIp:${packet.port} size=${packet.length}B"
                }
                val ann = LocalSendAnnouncement.fromJson(raw)
                if (ann == null) {
                    AppLogger.logger.w(tag = "LanDiscovery") {
                        "listenLoop: 协议不匹配或解析失败，from=$sourceIp raw=${raw.take(120)}"
                    }
                    continue
                }
                AppLogger.logger.i(tag = "LanDiscovery") {
                    "listenLoop: 解析成功 from=$sourceIp name=${ann.deviceName} id=${ann.deviceId.take(8)} " +
                        "port=${ann.httpPort} proto=${ann.appProtocol.take(20)}"
                }
                if (localDeviceId.isNotBlank() && ann.deviceId == localDeviceId) {
                    AppLogger.logger.d(tag = "LanDiscovery") {
                        "listenLoop: 收到自身公告，跳过 id=${ann.deviceId.take(8)}"
                    }
                    continue
                }
                val device = ann.toLanDevice(sourceIp)
                onPeerDiscovered(device, fromAnnounce = ann.announce)
                if (ann.announce) {
                    AppLogger.logger.i(tag = "LanDiscovery") {
                        "listenLoop: 发现对端 name=${device.deviceName} ip=$sourceIp port=${device.port} announce=true"
                    }
                }
            } catch (_: java.net.SocketTimeoutException) {
                // soTimeout 到期，继续循环
            } catch (_: SocketException) {
                if (running) {
                    _errors.value = "局域网监听异常"
                    AppLogger.logger.e(tag = "LanDiscovery") { "listenLoop: SocketException（监听结束）" }
                }
            } catch (e: Exception) {
                AppLogger.logger.d(tag = "LanDiscovery") { "listenLoop: 异常丢包: ${e.message}" }
            }
        }
        AppLogger.logger.d(tag = "LanDiscovery") { "listenLoop: 退出" }
    }

    private fun sendAnnounceOnce(socket: MulticastSocket, group: InetAddress) {
        val ann = localAnnouncement ?: return
        if (ann.deviceId.isBlank()) return
        val annWithTs = ann.copy(timestamp = System.currentTimeMillis())
        val data = annWithTs.toJson().toByteArray(Charsets.UTF_8)
        val pkt = DatagramPacket(data, data.size)
        var sentMulticast = false
        var sentBroadcast = false
        try {
            pkt.address = group
            pkt.port = DiscoveryConfig.UDP_PORT
            socket.send(pkt)
            sentMulticast = true
        } catch (e: Exception) {
            AppLogger.logger.w(tag = "LanDiscovery") { "udpAnnounce: 组播失败 ${e.message}" }
        }
        try {
            val bcast = broadcastAddress ?: LanNetworkUtil.subnetBroadcast(getLocalIpv4().orEmpty())
                ?: InetAddress.getByName("255.255.255.255")
            pkt.address = bcast
            pkt.port = DiscoveryConfig.UDP_PORT
            socket.send(pkt)
            sentBroadcast = true
        } catch (e: Exception) {
            AppLogger.logger.w(tag = "LanDiscovery") { "udpAnnounce: 广播失败 ${e.message}" }
        }
        if (sentMulticast || sentBroadcast) {
            AppLogger.logger.i(tag = "LanDiscovery") {
                "udpAnnounce: 已发送心跳 ${data.size}B multicast=$sentMulticast(${group.hostAddress}:${DiscoveryConfig.UDP_PORT}) " +
                    "broadcast=$sentBroadcast(${broadcastAddress?.hostAddress ?: "?"}:${DiscoveryConfig.UDP_PORT}) " +
                    "name=${ann.deviceName} id=${ann.deviceId.take(8)} port=${ann.httpPort}"
            }
        }
    }

    private suspend fun announceLoop(socket: MulticastSocket, group: InetAddress) {
        AppLogger.logger.i(tag = "LanDiscovery") {
            "announceLoop: 开始周期公告 name=${localAnnouncement?.deviceName} interval=${DiscoveryConfig.BROADCAST_INTERVAL_MS}ms"
        }
        while (running && socket.isBound) {
            try {
                sendAnnounceOnce(socket, group)
            } catch (e: Exception) {
                AppLogger.logger.w(tag = "LanDiscovery") { "announceLoop: 发送公告失败: ${e.message}" }
            }
            sweep()
            try {
                delay(DiscoveryConfig.BROADCAST_INTERVAL_MS)
            } catch (_: Exception) {
                break
            }
        }
        AppLogger.logger.d(tag = "LanDiscovery") { "announceLoop: 退出" }
    }

    /** UDP 发现对端后：写入列表；仅对 announce=true 触发 HTTP pair（LocalSend 两阶段）。 */
    private suspend fun onPeerDiscovered(device: LanDevice, fromAnnounce: Boolean) {
        upsertDevice(device)
        if (!fromAnnounce) return
        val now = System.currentTimeMillis()
        val last = lastPairReplyMs[device.deviceId] ?: 0L
        if (now - last < pairReplyCooldownMs) return
        lastPairReplyMs[device.deviceId] = now
        val handler = peerAnnounceHandler
        if (handler == null) {
            AppLogger.logger.w(tag = "LanDiscovery") { "onPeerDiscovered: 未设置 peerAnnounceHandler，跳过 HTTP 反向登记" }
            return
        }
        runCatching { handler(device) }.onFailure { e ->
            AppLogger.logger.w(tag = "LanDiscovery") { "onPeerDiscovered: HTTP 反向登记失败 ip=${device.ipAddress}: ${e.message}" }
        }
    }

    /**
     * 子网 HTTP 扫描兜底：UDP 被路由器/AP 隔离时，仍可通过局域网 IP 发现对端。
     */
    private suspend fun subnetScanLoop() {
        val handler = subnetProbeHandler
        if (handler == null) {
            AppLogger.logger.d(tag = "LanDiscovery") { "subnetScanLoop: 未设置 subnetProbeHandler，跳过" }
            return
        }
        AppLogger.logger.i(tag = "LanDiscovery") { "subnetScanLoop: 启动子网 HTTP 扫描 timeout=${1200}ms" }
        var round = 0
        while (running) {
            round++
            val localIp = getLocalIpv4() ?: run {
                AppLogger.logger.w(tag = "LanDiscovery") { "subnetScanLoop: 无局域网 IPv4，5s 后重试" }
                delay(5_000)
                continue
            }
            val prefix = localIp.substringBeforeLast('.')
            val selfOctet = localIp.substringAfterLast('.').toIntOrNull()
            if (selfOctet == null) {
                AppLogger.logger.w(tag = "LanDiscovery") { "subnetScanLoop: 无法解析本机IP octet=$localIp" }
                delay(5_000)
                continue
            }
            val subnet = "$prefix.0/24"
            val batchSize = 24
            AppLogger.logger.i(tag = "LanDiscovery") {
                "subnetScanLoop: 第${round}轮 扫描 $subnet (本机=$localIp selfOctet=$selfOctet) 并发=$batchSize"
            }
            var foundThisRound = 0
            var probeCount = 0
            var failCount = 0
            try {
                coroutineScope {
                    (1..254).chunked(batchSize).forEach { batch ->
                        if (!running) return@coroutineScope
                        batch.map { octet ->
                            async(Dispatchers.IO) {
                                if (octet == selfOctet || !running) return@async
                                val ip = "$prefix.$octet"
                                probeCount++
                                val device = runCatching { handler(ip) }.getOrNull()
                                if (device == null) {
                                    failCount++
                                    return@async
                                }
                                upsertDevice(device)
                                foundThisRound++
                                AppLogger.logger.i(tag = "LanDiscovery") {
                                    "subnetScanLoop: HTTP发现 name=${device.deviceName} ip=${device.ipAddress} port=${device.port}"
                                }
                            }
                        }.awaitAll()
                    }
                }
            } catch (e: Exception) {
                AppLogger.logger.w(tag = "LanDiscovery") { "subnetScanLoop: 扫描异常 ${e.message}" }
            }
            AppLogger.logger.i(tag = "LanDiscovery") {
                "subnetScanLoop: 第${round}轮完成 probes=$probeCount fails=$failCount found=$foundThisRound total=${deviceMap.size}"
            }
            delay(if (round == 1) 3_000 else 12_000)
        }
        AppLogger.logger.d(tag = "LanDiscovery") { "subnetScanLoop: 退出" }
    }

    private fun getLocalIpv4(): String? =
        getLocalLanIpv4() ?: lanInterface?.ipv4?.hostAddress
            ?: LanNetworkUtil.pickLanInterface()?.ipv4?.hostAddress

    private suspend fun sweep() {
        val now = System.currentTimeMillis()
        deviceMutex.withLock {
            val it = deviceMap.entries.iterator()
            while (it.hasNext()) {
                val entry = it.next()
                if (now - entry.value.lastSeenTime > DiscoveryConfig.DISCOVERY_TIMEOUT_MS) {
                    it.remove()
                }
            }
            _devices.value = deviceMap.values.toList()
        }
    }

    private fun releaseMulticastLockQuietly() {
        try {
            multicastLock?.close()
        } catch (_: Exception) {
        }
        multicastLock = null
    }

    override fun stop(clearDevices: Boolean) {
        running = false
        listenJob?.cancel()
        listenJob = null
        announceJob?.cancel()
        announceJob = null
        subnetScanJob?.cancel()
        subnetScanJob = null
        try {
            socket?.leaveGroup(InetAddress.getByName(DiscoveryConfig.MULTICAST_ADDRESS))
        } catch (_: Exception) {
        }
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
        broadcastAddress = null
        lanInterface = null
        lastPairReplyMs.clear()
        releaseMulticastLockQuietly()
        if (clearDevices) {
            deviceMap.clear()
            _devices.value = emptyList()
        }
        // 重启发现时的 UDP 清理用 Debug，避免用户误以为「搜索已停止」
        AppLogger.logger.d(tag = "LanDiscovery") {
            "udpReset: 已释放组播套接字 clearDevices=$clearDevices"
        }
    }

    override fun getDiscoveredDevices(): List<LanDevice> = _devices.value
}
