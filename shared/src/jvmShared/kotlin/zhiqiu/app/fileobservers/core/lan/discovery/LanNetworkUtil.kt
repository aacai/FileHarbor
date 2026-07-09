package zhiqiu.app.fileobservers.core.lan.discovery

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * 局域网网卡选择：优先带私有 IPv4 的 Wi‑Fi/以太网，排除 VPN/蜂窝隧道。
 */
internal object LanNetworkUtil {

    data class LanInterface(
        val networkInterface: NetworkInterface,
        val ipv4: Inet4Address,
        val broadcast: InetAddress?,
    )

    fun pickLanInterface(): LanInterface? {
        val candidates = runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .filter { ni ->
                    ni.isUp && !ni.isLoopback &&
                        !ni.name.startsWith("tun", ignoreCase = true) &&
                        !ni.name.startsWith("ppp", ignoreCase = true) &&
                        !ni.name.startsWith("rmnet", ignoreCase = true) &&
                        !ni.name.startsWith("dummy", ignoreCase = true)
                }
                .mapNotNull { ni -> toLanInterface(ni) }
        }.getOrDefault(emptyList())

        if (candidates.isEmpty()) return null

        return candidates.maxByOrNull { score(it.networkInterface.name) }
    }

    private fun toLanInterface(ni: NetworkInterface): LanInterface? {
        val addr = ni.interfaceAddresses
            .firstOrNull { ia ->
                val ip = ia.address
                ip is Inet4Address && !ip.isLoopbackAddress && isPrivateLan(ip)
            } ?: return null
        val ip = addr.address as Inet4Address
        val host = ip.hostAddress.orEmpty()
        val bcast = addr.broadcast ?: subnetBroadcast(host)
        return LanInterface(
            networkInterface = ni,
            ipv4 = ip,
            broadcast = bcast,
        )
    }

    /** Android 上 interfaceAddresses.broadcast 常为 null，按 /24 推算 x.x.x.255 */
    fun subnetBroadcast(ipv4: String): InetAddress? = runCatching {
        val prefix = ipv4.substringBeforeLast('.')
        if (prefix == ipv4 || prefix.isBlank()) return null
        InetAddress.getByName("$prefix.255")
    }.getOrNull()

    private fun isPrivateLan(ip: Inet4Address): Boolean {
        val b = ip.address
        if (b.size != 4) return false
        val b0 = b[0].toInt() and 0xFF
        val b1 = b[1].toInt() and 0xFF
        return when (b0) {
            10 -> true
            172 -> b1 in 16..31
            192 -> b1 == 168
            else -> false
        }
    }

    private fun score(name: String): Int {
        val n = name.lowercase()
        return when {
            n.startsWith("wlan") || n.startsWith("wifi") -> 100
            n.startsWith("eth") -> 90
            n.startsWith("ap") || n.startsWith("swlan") -> 80
            else -> 10
        }
    }
}
