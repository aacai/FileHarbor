package zhiqiu.app.fileobservers.core.lan.discovery

internal actual fun bindAppToWifiNetwork(): String? =
    LanNetworkUtil.pickLanInterface()?.ipv4?.hostAddress

internal actual fun releaseWifiNetworkBinding() = Unit
