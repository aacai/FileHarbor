package zhiqiu.app.fileobservers.core.lan.discovery

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import zhiqiu.app.fileobservers.domain.model.LanDevice

/**
 * 局域网发现服务抽象（commonMain 接口）。
 * 具体实现为本 App 专用 UDP 心跳发现。
 */
interface LanDiscovery {
    /** 当前在线设备快照（已过滤过期、已排除自身）。 */
    val devices: Flow<List<LanDevice>>

    /** 错误信息流（启动失败等）。 */
    val errors: StateFlow<String?>

    /** 设置本机公告信息。 */
    fun setLocalInfo(deviceId: String, alias: String, port: Int, deviceType: String, protocol: String)

    /** 启动发现，成功返回 true。 */
    fun start(scope: CoroutineScope): Boolean

    /** 停止并释放资源；[clearDevices] 为 false 时保留已发现列表（重启发现时用）。 */
    fun stop(clearDevices: Boolean = true)

    /** 当前在线设备列表。 */
    fun getDiscoveredDevices(): List<LanDevice>

    /** 外部写入设备（HTTP pair 成功等场景）。 */
    suspend fun upsertDevice(device: LanDevice) {}

    /**
     * 收到对端 UDP 心跳后回调。
     * 应用层应在此发起 HTTP `/fo/lan/pair` 反向登记（LocalSend 两阶段发现）。
     */
    fun setPeerAnnounceHandler(handler: (suspend (LanDevice) -> Unit)?) {}

    /**
     * 子网扫描时对每个 IP 的探测回调；返回非 null 表示发现设备。
     */
    fun setSubnetProbeHandler(handler: (suspend (String) -> LanDevice?)?) {}
}

expect fun createLanDiscovery(): LanDiscovery
