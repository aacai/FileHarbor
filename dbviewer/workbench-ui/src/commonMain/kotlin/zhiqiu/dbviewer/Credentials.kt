package zhiqiu.dbviewer

interface Credentials {
    suspend fun load(account: String): String?
    suspend fun save(account: String, password: String)
    suspend fun forget(account: String)
}

fun credentialAccount(pg: Boolean, port: Int, user: String) =
    "${if (pg) "postgresql" else "mysql"}://127.0.0.1:$port/${user.trim()}"
