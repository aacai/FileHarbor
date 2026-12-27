package zhiqiu.app.fileharbor.core.lan.transport
import zhiqiu.app.fileharbor.currentTimeMillis

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import zhiqiu.app.fileharbor.data.room.TransferRecordDao
import zhiqiu.app.fileharbor.data.room.TransferRecordEntity
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * 传输会话管理
 * 管理文件传输会话的整个生命周期
 */
class TransferSessionManager(
    private val transferRecordDao: TransferRecordDao? = null,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val sessions = ConcurrentHashMap<String, TransferSession>()
    private val _activeSessions = MutableStateFlow<List<TransferSession>>(emptyList())
    private val cancelSignals = ConcurrentHashMap<String, Boolean>()
    private val retryCounters = ConcurrentHashMap<String, Int>()

    companion object {
        const val MAX_RETRY_COUNT = 3
        const val RETRY_DELAY_MS = 5000L
    }

    /**
     * 活动会话列表
     */
    val activeSessions: StateFlow<List<TransferSession>> = _activeSessions.asStateFlow()

    /**
     * 创建新的传输会话
     * @param sourceDevice 源设备信息
     * @param targetDevice 目标设备信息
     * @param files 要传输的文件列表
     * @return 新创建的会话
     */
    fun create(
        sourceDevice: DeviceInfo,
        targetDevice: DeviceInfo,
        files: List<FileMetadata>
    ): TransferSession {
        val sessionId = UUID.randomUUID().toString()
        val session = TransferSession(
            sessionId = sessionId,
            sourceDevice = sourceDevice,
            targetDevice = targetDevice,
            files = files,
            status = TransferStatus.PENDING,
            startTime = currentTimeMillis(),
            transferredBytes = 0L,
            retryCount = 0
        )

        sessions[sessionId] = session
        cancelSignals[sessionId] = false
        updateActiveSessions()

        return session
    }

    /**
     * 取消传输会话
     * @param sessionId 会话ID
     * @return 是否成功取消
     */
    fun cancel(sessionId: String): Boolean {
        val session = sessions[sessionId] ?: return false
        if (session.status == TransferStatus.COMPLETED) return false

        cancelSignals[sessionId] = true
        sessions[sessionId] = session.copy(
            status = TransferStatus.CANCELLED,
            endTime = currentTimeMillis()
        )
        updateActiveSessions()

        scope.launch {
            saveSession(sessionId)
        }

        return true
    }

    /**
     * 检查会话是否被取消
     * @param sessionId 会话ID
     * @return 是否已取消
     */
    fun isCancelled(sessionId: String): Boolean = cancelSignals[sessionId] == true

    /**
     * 标记会话为错误状态
     * @param sessionId 会话ID
     * @param errorMessage 错误信息
     * @return 是否成功标记
     */
    fun error(sessionId: String, errorMessage: String): Boolean {
        val session = sessions[sessionId] ?: return false

        sessions[sessionId] = session.copy(
            status = TransferStatus.FAILED,
            endTime = currentTimeMillis(),
            errorMessage = errorMessage
        )
        updateActiveSessions()

        scope.launch {
            saveSession(sessionId)
        }

        return true
    }

    /**
     * 完成传输会话
     * @param sessionId 会话ID
     * @return 是否成功完成
     */
    fun complete(sessionId: String): Boolean {
        val session = sessions[sessionId] ?: return false
        if (session.status != TransferStatus.IN_PROGRESS) return false

        sessions[sessionId] = session.copy(
            status = TransferStatus.COMPLETED,
            endTime = currentTimeMillis()
        )
        cancelSignals.remove(sessionId)
        updateActiveSessions()

        scope.launch {
            saveSession(sessionId)
        }

        return true
    }

    /**
     * 获取会话信息
     * @param sessionId 会话ID
     * @return 会话信息
     */
    fun getSession(sessionId: String): TransferSession? = sessions[sessionId]

    /**
     * 更新会话状态为进行中
     * @param sessionId 会话ID
     */
    fun startProgress(sessionId: String) {
        val session = sessions[sessionId] ?: return
        if (session.status != TransferStatus.PENDING) return

        sessions[sessionId] = session.copy(status = TransferStatus.IN_PROGRESS)
        updateActiveSessions()
    }

    /**
     * 更新传输进度
     * @param sessionId 会话ID
     * @param transferredBytes 已传输字节数
     */
    fun updateProgress(sessionId: String, transferredBytes: Long) {
        val session = sessions[sessionId] ?: return
        if (session.status != TransferStatus.IN_PROGRESS) return

        sessions[sessionId] = session.copy(transferredBytes = transferredBytes)
    }

    /**
     * 获取活动会话列表
     * @return 正在进行的活动会话列表
     */
    fun getActiveSessions(): List<TransferSession> = _activeSessions.value

    /**
     * 清理已完成的会话
     */
    fun clearCompletedSessions() {
        sessions.entries.removeAll {
            it.value.status == TransferStatus.COMPLETED ||
            it.value.status == TransferStatus.CANCELLED ||
            it.value.status == TransferStatus.FAILED
        }
        cancelSignals.keys.retainAll(sessions.keys)
        retryCounters.keys.retainAll(sessions.keys)
        updateActiveSessions()
    }

    /**
     * 检查是否可以重试
     * @param sessionId 会话ID
     * @return 是否可以重试
     */
    fun canRetry(sessionId: String): Boolean {
        val session = sessions[sessionId] ?: return false
        if (session.status != TransferStatus.FAILED) return false
        val currentRetryCount = retryCounters.getOrDefault(sessionId, 0)
        return currentRetryCount < MAX_RETRY_COUNT
    }

    /**
     * 增加重试计数
     * @param sessionId 会话ID
     * @return 当前重试次数
     */
    fun incrementRetry(sessionId: String): Int {
        val session = sessions[sessionId] ?: return -1
        val newCount = retryCounters.getOrDefault(sessionId, 0) + 1
        retryCounters[sessionId] = newCount

        sessions[sessionId] = session.copy(
            status = TransferStatus.PENDING,
            retryCount = newCount,
            errorMessage = null
        )
        cancelSignals[sessionId] = false
        updateActiveSessions()

        return newCount
    }

    /**
     * 获取重试延迟时间
     * @return 延迟毫秒数
     */
    fun getRetryDelay(): Long = RETRY_DELAY_MS

    /**
     * 保存会话到数据库
     * @param sessionId 会话ID
     */
    private suspend fun saveSession(sessionId: String) {
        val dao = transferRecordDao ?: return
        val session = sessions[sessionId] ?: return

        val totalSize = session.files.sumOf { it.size }
        val entity = TransferRecordEntity(
            sessionId = session.sessionId,
            fileName = session.files.firstOrNull()?.name ?: "unknown",
            fileSize = totalSize,
            sourceDeviceId = session.sourceDevice.deviceId,
            sourceDeviceName = session.sourceDevice.deviceName,
            targetDeviceId = session.targetDevice.deviceId,
            targetDeviceName = session.targetDevice.deviceName,
            status = session.status.name,
            startTime = session.startTime,
            endTime = session.endTime,
            errorMessage = session.errorMessage,
            transferredBytes = session.transferredBytes,
            retryCount = session.retryCount
        )

        dao.insert(entity)
    }

    /**
     * 从数据库加载历史会话
     */
    suspend fun loadSessions() {
        val dao = transferRecordDao ?: return
        val records = dao.getActiveSessions()

        records.forEach { record ->
            if (sessions.containsKey(record.sessionId)) return@forEach

            val session = TransferSession(
                sessionId = record.sessionId,
                sourceDevice = DeviceInfo(
                    deviceId = record.sourceDeviceId,
                    deviceName = record.sourceDeviceName,
                    deviceType = "",
                    ipAddress = "",
                    port = 0
                ),
                targetDevice = DeviceInfo(
                    deviceId = record.targetDeviceId,
                    deviceName = record.targetDeviceName,
                    deviceType = "",
                    ipAddress = "",
                    port = 0
                ),
                files = listOf(FileMetadata(name = record.fileName, size = record.fileSize)),
                status = TransferStatus.valueOf(record.status),
                startTime = record.startTime,
                endTime = record.endTime,
                errorMessage = record.errorMessage,
                transferredBytes = record.transferredBytes,
                retryCount = record.retryCount
            )
            sessions[record.sessionId] = session
            retryCounters[record.sessionId] = record.retryCount
        }
        updateActiveSessions()
    }

    /**
     * 更新活动会话列表
     */
    private fun updateActiveSessions() {
        _activeSessions.value = sessions.values
            .filter { it.status != TransferStatus.COMPLETED && it.status != TransferStatus.CANCELLED && it.status != TransferStatus.FAILED }
            .toList()
    }
}

/**
 * 传输会话数据类
 */
@Serializable
data class TransferSession(
    val sessionId: String,
    val sourceDevice: DeviceInfo,
    val targetDevice: DeviceInfo,
    val files: List<FileMetadata>,
    val status: TransferStatus,
    val startTime: Long,
    val endTime: Long? = null,
    val errorMessage: String? = null,
    val transferredBytes: Long = 0L,
    val retryCount: Int = 0
) {
    /**
     * 计算传输进度百分比
     */
    fun progressPercent(): Int {
        val totalSize = files.sumOf { it.size }
        if (totalSize == 0L) return 0
        return ((transferredBytes.toDouble() / totalSize) * 100).toInt().coerceIn(0, 100)
    }
}

/**
 * 设备信息
 */
@Serializable
data class DeviceInfo(
    val deviceId: String,
    val deviceName: String,
    val deviceType: String,
    val ipAddress: String,
    val port: Int
)

/**
 * 传输状态
 */
@Serializable
enum class TransferStatus {
    PENDING,      // 等待确认
    IN_PROGRESS,  // 正在传输
    COMPLETED,    // 已完成
    CANCELLED,    // 已取消
    FAILED        // 失败
}
