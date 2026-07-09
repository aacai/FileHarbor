package zhiqiu.app.fileobservers.core.lan.transport

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * TransferSessionManager 单元测试
 */
class TransferSessionManagerTest {

    @Test
    fun testCreateSession() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo(
            deviceId = "device-1",
            deviceName = "Source Device",
            deviceType = "COMPUTER",
            ipAddress = "192.168.1.1",
            port = 53318
        )
        val targetDevice = DeviceInfo(
            deviceId = "device-2",
            deviceName = "Target Device",
            deviceType = "PHONE",
            ipAddress = "192.168.1.2",
            port = 53318
        )
        val files = listOf(
            FileMetadata(name = "test.txt", size = 1024)
        )

        val session = manager.create(sourceDevice, targetDevice, files)

        assertNotNull(session)
        assertEquals(TransferStatus.PENDING, session.status)
        assertTrue(session.sessionId.isNotEmpty())
        assertEquals(sourceDevice, session.sourceDevice)
        assertEquals(targetDevice, session.targetDevice)
        assertEquals(files, session.files)
    }

    @Test
    fun testGetSession() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)

        val retrievedSession = manager.getSession(session.sessionId)
        assertNotNull(retrievedSession)
        assertEquals(session.sessionId, retrievedSession.sessionId)
    }

    @Test
    fun testGetNonExistentSession() {
        val manager = TransferSessionManager()

        val session = manager.getSession("non-existent-id")
        assertNull(session)
    }

    @Test
    fun testStartProgress() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)
        manager.startProgress(session.sessionId)

        val updatedSession = manager.getSession(session.sessionId)
        assertNotNull(updatedSession)
        assertEquals(TransferStatus.IN_PROGRESS, updatedSession.status)
    }

    @Test
    fun testCompleteSession() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)
        manager.startProgress(session.sessionId)
        val result = manager.complete(session.sessionId)

        assertTrue(result)
        val completedSession = manager.getSession(session.sessionId)
        assertNotNull(completedSession)
        assertEquals(TransferStatus.COMPLETED, completedSession.status)
        assertNotNull(completedSession.endTime)
    }

    @Test
    fun testCompleteNonInProgressSession() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)
        // 尝试完成 PENDING 状态的会话
        val result = manager.complete(session.sessionId)

        assertFalse(result)
    }

    @Test
    fun testCancelSession() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)
        val result = manager.cancel(session.sessionId)

        assertTrue(result)
        val cancelledSession = manager.getSession(session.sessionId)
        assertNotNull(cancelledSession)
        assertEquals(TransferStatus.CANCELLED, cancelledSession.status)
        assertNotNull(cancelledSession.endTime)
    }

    @Test
    fun testCancelCompletedSession() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)
        manager.startProgress(session.sessionId)
        manager.complete(session.sessionId)

        // 尝试取消已完成的会话
        val result = manager.cancel(session.sessionId)
        assertFalse(result)
    }

    @Test
    fun testErrorSession() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)
        val errorMessage = "Network error"
        val result = manager.error(session.sessionId, errorMessage)

        assertTrue(result)
        val errorSession = manager.getSession(session.sessionId)
        assertNotNull(errorSession)
        assertEquals(TransferStatus.FAILED, errorSession.status)
        assertEquals(errorMessage, errorSession.errorMessage)
        assertNotNull(errorSession.endTime)
    }

    @Test
    fun testIsCancelled() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)

        assertFalse(manager.isCancelled(session.sessionId))

        manager.cancel(session.sessionId)

        assertTrue(manager.isCancelled(session.sessionId))
    }

    @Test
    fun testUpdateProgress() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)
        manager.startProgress(session.sessionId)
        manager.updateProgress(session.sessionId, 512)

        val updatedSession = manager.getSession(session.sessionId)
        assertNotNull(updatedSession)
        assertEquals(512, updatedSession.transferredBytes)
    }

    @Test
    fun testGetActiveSessions() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)

        // 创建两个会话
        val session1 = manager.create(sourceDevice, targetDevice, listOf(FileMetadata("file1.txt", 1024)))
        val session2 = manager.create(sourceDevice, targetDevice, listOf(FileMetadata("file2.txt", 2048)))

        manager.startProgress(session1.sessionId)

        // 完成第一个会话
        manager.complete(session1.sessionId)

        // 只有 session2 应该在活动会话列表中
        val activeSessions = manager.getActiveSessions()
        assertEquals(1, activeSessions.size)
        assertEquals(session2.sessionId, activeSessions[0].sessionId)
    }

    @Test
    fun testClearCompletedSessions() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)

        val session1 = manager.create(sourceDevice, targetDevice, listOf(FileMetadata("file1.txt", 1024)))
        val session2 = manager.create(sourceDevice, targetDevice, listOf(FileMetadata("file2.txt", 2048)))

        manager.startProgress(session1.sessionId)
        manager.complete(session1.sessionId)

        manager.clearCompletedSessions()

        // 已完成的会话应该被清除
        assertNull(manager.getSession(session1.sessionId))
        // PENDING 状态的会话应该保留
        assertNotNull(manager.getSession(session2.sessionId))
    }

    @Test
    fun testCanRetry() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)

        // PENDING 状态不能重试
        assertFalse(manager.canRetry(session.sessionId))

        // 设置为 FAILED 状态
        manager.error(session.sessionId, "Error")

        // FAILED 状态可以重试（未超过最大次数）
        assertTrue(manager.canRetry(session.sessionId))

        // 增加重试次数到最大值
        manager.incrementRetry(session.sessionId)
        manager.incrementRetry(session.sessionId)
        manager.incrementRetry(session.sessionId)

        // 超过最大次数后不能重试
        assertFalse(manager.canRetry(session.sessionId))
    }

    @Test
    fun testIncrementRetry() {
        val manager = TransferSessionManager()
        val sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318)
        val targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318)
        val files = listOf(FileMetadata("test.txt", 1024))

        val session = manager.create(sourceDevice, targetDevice, files)
        manager.error(session.sessionId, "Error")

        val retryCount1 = manager.incrementRetry(session.sessionId)
        assertEquals(1, retryCount1)

        val retryCount2 = manager.incrementRetry(session.sessionId)
        assertEquals(2, retryCount2)

        val updatedSession = manager.getSession(session.sessionId)
        assertNotNull(updatedSession)
        assertEquals(2, updatedSession.retryCount)
        assertEquals(TransferStatus.PENDING, updatedSession.status)
        assertNull(updatedSession.errorMessage)
    }

    @Test
    fun testProgressPercent() {
        val session = TransferSession(
            sessionId = "test-session",
            sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318),
            targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318),
            files = listOf(FileMetadata("test.txt", 1000)),
            status = TransferStatus.IN_PROGRESS,
            startTime = System.currentTimeMillis(),
            transferredBytes = 500
        )

        assertEquals(50, session.progressPercent())
    }

    @Test
    fun testProgressPercentWithZeroTotal() {
        val session = TransferSession(
            sessionId = "test-session",
            sourceDevice = DeviceInfo("device-1", "Source", "COMPUTER", "192.168.1.1", 53318),
            targetDevice = DeviceInfo("device-2", "Target", "PHONE", "192.168.1.2", 53318),
            files = listOf(FileMetadata("test.txt", 0)),
            status = TransferStatus.IN_PROGRESS,
            startTime = System.currentTimeMillis(),
            transferredBytes = 0
        )

        assertEquals(0, session.progressPercent())
    }
}