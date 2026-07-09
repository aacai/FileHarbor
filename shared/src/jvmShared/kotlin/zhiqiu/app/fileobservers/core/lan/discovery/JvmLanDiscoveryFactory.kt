package zhiqiu.app.fileobservers.core.lan.discovery

/**
 * JVM 平台（Android / 桌面）共用的发现服务工厂。
 * 实际返回 LocalSend 兼容的组播发现实现。
 */
object JvmLanDiscoveryFactory {
    fun create(): LanDiscovery = LocalSendDiscovery()
}
