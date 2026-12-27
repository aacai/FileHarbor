package zhiqiu.app.fileharbor.core.ftp
import zhiqiu.app.fileharbor.currentTimeMillis

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.apache.ftpserver.FtpServer
import org.apache.ftpserver.FtpServerFactory
import org.apache.ftpserver.listener.ListenerFactory
import org.apache.ftpserver.usermanager.impl.BaseUser
import org.apache.ftpserver.usermanager.impl.WritePermission
import org.apache.ftpserver.usermanager.impl.ConcurrentLoginPermission
import org.apache.ftpserver.usermanager.PropertiesUserManagerFactory
import org.apache.ftpserver.DataConnectionConfigurationFactory
import java.net.NetworkInterface
import zhiqiu.app.fileharbor.getDefaultStoragePath

data class FtpClientInfo(
    val address: String,
    val username: String,
    val loginTime: Long = currentTimeMillis()
)

class FtpServerManager private constructor() {

    enum class ServerState {
        STOPPED, RUNNING, ERROR
    }

    companion object {
        private var _instance: FtpServerManager? = null

        val instance: FtpServerManager
            get() = _instance ?: FtpServerManager().also { _instance = it }
    }

    private val _state = MutableStateFlow(ServerState.STOPPED)
    val state: StateFlow<ServerState> = _state.asStateFlow()

    private val _port = MutableStateFlow(2121)
    val port: StateFlow<Int> = _port.asStateFlow()

    private val _anonymousEnabled = MutableStateFlow(true)
    val anonymousEnabled: StateFlow<Boolean> = _anonymousEnabled.asStateFlow()

    private val _username = MutableStateFlow("ftp")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _password = MutableStateFlow("ftp")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _sharedDir = MutableStateFlow(getDefaultStoragePath())
    val sharedDir: StateFlow<String> = _sharedDir.asStateFlow()

    private val _clients = MutableStateFlow<List<FtpClientInfo>>(emptyList())
    val clients: StateFlow<List<FtpClientInfo>> = _clients.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _serverIp = MutableStateFlow("127.0.0.1")
    val serverIp: StateFlow<String> = _serverIp.asStateFlow()

    private var server: FtpServer? = null

    init {
        _serverIp.value = getLocalIpAddress()
    }

    fun setPort(port: Int) {
        _port.value = port.coerceIn(1, 65535)
    }

    fun setAnonymousEnabled(enabled: Boolean) {
        _anonymousEnabled.value = enabled
    }

    fun setUsername(username: String) {
        _username.value = username
    }

    fun setPassword(password: String) {
        _password.value = password
    }

    fun setSharedDir(dir: String) {
        _sharedDir.value = dir
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun start(): Boolean {
        if (_state.value == ServerState.RUNNING) return true

        try {
            _serverIp.value = getLocalIpAddress()

            if (RustFtp.available) {
                RustFtp.startServer(
                    _sharedDir.value, _port.value, _serverIp.value, _anonymousEnabled.value,
                    _username.value, _password.value,
                )
                _state.value = ServerState.RUNNING
                _errorMessage.value = null
                return true
            }

            val factory = FtpServerFactory()

            val dataConnectionConfig = DataConnectionConfigurationFactory()
            dataConnectionConfig.passiveExternalAddress = _serverIp.value
            dataConnectionConfig.passivePorts = "30000-30099"

            val listenerFactory = ListenerFactory()
            listenerFactory.port = _port.value
            listenerFactory.dataConnectionConfiguration = dataConnectionConfig.createDataConnectionConfiguration()
            factory.addListener("default", listenerFactory.createListener())

            val userManagerFactory = PropertiesUserManagerFactory()
            val userManager = userManagerFactory.createUserManager()

            if (_anonymousEnabled.value) {
                val anonUser = BaseUser()
                anonUser.name = "anonymous"
                anonUser.password = "anonymous@example.com"
                anonUser.homeDirectory = _sharedDir.value
                anonUser.setEnabled(true)
                val authorities = mutableListOf<org.apache.ftpserver.ftplet.Authority>()
                authorities.add(WritePermission())
                authorities.add(ConcurrentLoginPermission(32, 32))
                anonUser.setAuthorities(authorities)
                userManager.save(anonUser)
            }

            if (_username.value.isNotBlank()) {
                val user = BaseUser()
                user.name = _username.value
                user.password = _password.value
                user.homeDirectory = _sharedDir.value
                user.setEnabled(true)
                val authorities = mutableListOf<org.apache.ftpserver.ftplet.Authority>()
                authorities.add(WritePermission())
                authorities.add(ConcurrentLoginPermission(32, 32))
                user.setAuthorities(authorities)
                userManager.save(user)
            }

            factory.userManager = userManager

            val ftpServer = factory.createServer()
            ftpServer.start()
            server = ftpServer

            _state.value = ServerState.RUNNING
            _errorMessage.value = null
            return true
        } catch (e: Exception) {
            _state.value = ServerState.ERROR
            _errorMessage.value = e.message ?: "Unknown error"
            return false
        }
    }

    /** App 进程存活期间保持服务；已运行则直接返回。 */
    fun ensureStarted(): Boolean {
        if (_state.value == ServerState.RUNNING) return true
        return start()
    }

    fun stop() {
        try {
            if (RustFtp.available) RustFtp.stopServer()
            server?.stop()
            server = null
            _state.value = ServerState.STOPPED
            _clients.value = emptyList()
            _errorMessage.value = null
        } catch (e: Exception) {
            _errorMessage.value = e.message ?: "Failed to stop server"
        }
    }

    fun restart() {
        stop()
        start()
    }

    fun getFtpUrl(): String {
        return "ftp://${_serverIp.value}:${_port.value}"
    }

    private fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (networkInterface.isLoopback || !networkInterface.isUp) continue

                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (!address.isLoopbackAddress && address is java.net.Inet4Address) {
                        return address.hostAddress ?: "127.0.0.1"
                    }
                }
            }
        } catch (_: Exception) {
        }
        return "127.0.0.1"
    }

    fun dispose() {
        stop()
    }
}
