package zhiqiu.app.fileobservers.core.lan.discovery

actual fun createLanDiscovery(): LanDiscovery = JvmLanDiscoveryFactory.create()
