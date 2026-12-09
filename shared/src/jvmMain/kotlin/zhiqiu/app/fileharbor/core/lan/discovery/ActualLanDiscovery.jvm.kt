package zhiqiu.app.fileharbor.core.lan.discovery

actual fun createLanDiscovery(): LanDiscovery = JvmLanDiscoveryFactory.create()
