package zhiqiu.app.fileharbor.core.util

/** 打开远端数据库会话；各平台用 expect/actual 提供实现。 */
expect fun openRemoteSession(
    type: String,
    host: String,
    port: Int,
    database: String,
    user: String,
    password: String,
): DbSession
