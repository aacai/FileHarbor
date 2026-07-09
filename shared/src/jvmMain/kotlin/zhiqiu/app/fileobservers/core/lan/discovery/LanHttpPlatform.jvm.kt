package zhiqiu.app.fileobservers.core.lan.discovery

actual suspend fun lanHttpPing(ip: String, port: Int): LocalSendRegisterResponseDto? =
    LanHttpProbe.ping(ip, port)

actual suspend fun lanHttpPair(
    ip: String,
    port: Int,
    payload: LocalSendRegisterDto,
): LocalSendRegisterResponseDto? = LanHttpProbe.pair(ip, port, payload)

actual fun getLocalLanIpv4(): String? = LanNetworkUtil.pickLanInterface()?.ipv4?.hostAddress
