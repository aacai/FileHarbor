package zhiqiu.app.fileharbor.core.util

actual fun openRemoteSession(
    type: String,
    host: String,
    port: Int,
    database: String,
    user: String,
    password: String,
): DbSession = throw UnsupportedOperationException("Android 暂不支持远端数据库直连，请通过 HTTP 网关访问")
