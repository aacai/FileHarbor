package zhiqiu.app.fileobservers.ui.screen.lan

import zhiqiu.app.fileobservers.core.lan.transport.HttpFileServer
import zhiqiu.app.fileobservers.domain.model.TransferProgress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * 传输进度显示/合并逻辑回归测试。
 *
 * 背景：高速/小文件接收端曾因 HttpFileServer 节流跳过所有中间进度，
 * 导致气泡在完成前 live 一直为 null，只能靠 localPath 兜底 → 全程显示 0%。
 * 修复后气泡改由 live 进度（含 0% 种子/100% 终态/-1 失败态）驱动。
 * 本测试锁定这两块纯决策逻辑，防止再次回退。
 */
class TransferProgressLogicTest {

    private fun progress(
        sessionId: String,
        percentage: Int,
        bytes: Long = 0,
        total: Long = 0,
        speed: Long = 0
    ) = TransferProgress(
        sessionId = sessionId,
        bytesTransferred = bytes,
        totalBytes = total,
        percentage = percentage,
        speed = speed,
        remainingTime = 0
    )

    // ---------- resolveAttachmentPercent ----------

    @Test
    fun noLiveNoLocalPath_showsInProgressZero() {
        assertEquals(0, resolveAttachmentPercent(live = null, hasLocalPath = false))
    }

    @Test
    fun noLiveWithLocalPath_fallsBackToComplete() {
        assertEquals(100, resolveAttachmentPercent(live = null, hasLocalPath = true))
    }

    @Test
    fun liveProgressTakesPriorityOverFallback() {
        assertEquals(42, resolveAttachmentPercent(progress("s", 42), hasLocalPath = false))
    }

    /** 核心回归点：接收端极快，live 已到 100 但 localPath 尚未回填，也必须显示完成而非 0%。 */
    @Test
    fun fastReceiver_liveCompleteBeforeLocalPath_showsHundred() {
        assertEquals(100, resolveAttachmentPercent(progress("s", 100), hasLocalPath = false))
    }

    /** 0% 种子存在时显示进行中 0%，与"完全无 live"数值相同，但后续会被真实进度覆盖。 */
    @Test
    fun seedZeroLive_showsZero() {
        assertEquals(0, resolveAttachmentPercent(progress("s", 0), hasLocalPath = false))
    }

    /** 落盘失败保留 -1 失败态，不能再退化成假 0%。 */
    @Test
    fun failedLive_showsMinusOne() {
        assertEquals(-1, resolveAttachmentPercent(progress("s", -1), hasLocalPath = false))
    }

    /**
     * 接收端图片：落盘成功后 localPath 非空、无 live 进度，应判为完成(100)而非失败(-1)。
     * 这是「接收图片显示感叹号」的反向断言——若 resolveAttachmentPercent 在此返回 -1，
     * 气泡就会显示感叹号且无法预览。
     */
    @Test
    fun receivedImage_withLocalPathAfterCompletion_showsHundredNotFailed() {
        val percent = resolveAttachmentPercent(live = null, hasLocalPath = true)
        assertEquals(100, percent)
        assertFalse(percent == -1, "落盘成功的图片不应显示失败态（感叹号）")
    }

    // ---------- mergeTransferProgress ----------

    @Test
    fun merge_appendsWhenSessionAbsent() {
        val result = mergeTransferProgress(emptyList(), progress("a", 0), finished = emptySet())
        assertEquals(1, result.size)
        assertEquals("a", result[0].sessionId)
        assertEquals(0, result[0].percentage)
    }

    @Test
    fun merge_replacesExistingSessionInPlace() {
        val existing = listOf(progress("a", 0), progress("b", 30))
        val result = mergeTransferProgress(existing, progress("a", 100), finished = emptySet())
        assertEquals(2, result.size)
        // 顺序保持，a 被原地替换为 100
        assertEquals("a", result[0].sessionId)
        assertEquals(100, result[0].percentage)
        assertEquals("b", result[1].sessionId)
        assertEquals(30, result[1].percentage)
    }

    /** 快接收典型序列：种子 0% → 直接 100%，气泡一路由 live 驱动，最终 100。 */
    @Test
    fun merge_fastReceiverSeedThenComplete() {
        var list = mergeTransferProgress(emptyList(), progress("s", 0), finished = emptySet())
        list = mergeTransferProgress(list, progress("s", 100, bytes = 1024, total = 1024), finished = emptySet())
        assertEquals(1, list.size)
        assertEquals(100, list[0].percentage)
        assertEquals(1024, list[0].bytesTransferred)
    }

    @Test
    fun merge_ignoresFinishedSession() {
        val existing = listOf(progress("a", 50))
        val result = mergeTransferProgress(existing, progress("a", 80), finished = setOf("a"))
        // 已完成/失败的 session 不被复活：返回原列表本身
        assertSame(existing, result)
        assertEquals(50, result[0].percentage)
    }

    // ---------- 接收端图片落盘（moveFileToDestination） ----------

    /**
     * 模拟「接收端收到图片」：发送端在 query 里把 fileName 做 URL 编码写临时文件，
     * 而在 JSON 元数据里是原文。moveFileToDestination 改用 sessionId_ 前缀定位临时文件，
     * 因此无论 fileName 编码是否一致都能正确搬运，并保留原始文件名。
     */
    @Test
    fun moveFileToDestination_movesSessionPrefixedTempFile_keepingOriginalName() {
        val tmp = java.io.File(
            System.getProperty("java.io.tmpdir"),
            "lanrecv-test-${System.nanoTime()}"
        ).apply { mkdirs() }
        try {
            val server = HttpFileServer(tempDirectory = tmp.absolutePath)
            val sessionId = "sess-img-1"
            val fileName = "风景.png" // 含非 ASCII，正是 query 编码差异的高发区
            val tempFile = java.io.File(java.io.File(tmp, "lan-transfer"), "${sessionId}_$fileName")
                .apply { parentFile.mkdirs(); writeText("fake-image-bytes") }

            val destDir = java.io.File(tmp, "received")
            val result = server.moveFileToDestination(sessionId, fileName, destDir.absolutePath)

            assertTrue(result.isSuccess, "接收端图片应搬运成功（否则气泡会显示感叹号/无法预览）")
            val moved = result.getOrNull()!!
            assertTrue(moved.exists(), "落盘文件应存在")
            assertEquals(fileName, moved.name, "目标文件名应保持原文")
            assertFalse(tempFile.exists(), "临时文件应已被移走")
        } finally {
            tmp.deleteRecursively()
        }
    }

    /** cleanupTempFile 同样按 sessionId_ 前缀清理，应与 moveFileToDestination 行为一致。 */
    @Test
    fun cleanupTempFile_removesSessionPrefixedTempFile() {
        val tmp = java.io.File(
            System.getProperty("java.io.tmpdir"),
            "lanrecv-test-${System.nanoTime()}"
        ).apply { mkdirs() }
        try {
            val server = HttpFileServer(tempDirectory = tmp.absolutePath)
            val sessionId = "sess-clean-1"
            val tempFile = java.io.File(java.io.File(tmp, "lan-transfer"), "${sessionId}_x.png")
                .apply { parentFile.mkdirs(); writeText("x") }
            assertTrue(tempFile.exists())

            server.cleanupTempFile(sessionId, "x.png")

            assertFalse(tempFile.exists(), "cleanup 应删除 sessionId_ 前缀的临时文件")
        } finally {
            tmp.deleteRecursively()
        }
    }
}
