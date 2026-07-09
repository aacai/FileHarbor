package zhiqiu.app.fileobservers.core.lan.discovery

/** 局域网 HTTP 探测（commonMain 入口，Android 走 Wi‑Fi 绑定 + HttpURLConnection）。 */
expect suspend fun lanHttpPing(ip: String, port: Int): LocalSendRegisterResponseDto?

expect suspend fun lanHttpPair(
    ip: String,
    port: Int,
    payload: LocalSendRegisterDto,
): LocalSendRegisterResponseDto?

expect fun getLocalLanIpv4(): String?
