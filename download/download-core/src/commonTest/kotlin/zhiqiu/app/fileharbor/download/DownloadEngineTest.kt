package zhiqiu.app.fileharbor.download

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DownloadEngineTest {

    @Test
    fun m3u8MasterAndMediaParsing() {
        val master = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360
            low/playlist.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2400000,RESOLUTION=1280x720
            high/playlist.m3u8
        """.trimIndent()
        val parsed = M3u8Parser.parse(master, "https://cdn.example.com/live/index.m3u8")
        assertTrue(parsed.isMaster)
        assertEquals(2, parsed.variants.size)
        assertEquals(2400000, parsed.variants.first().bandwidth)
        assertEquals("https://cdn.example.com/live/high/playlist.m3u8", parsed.variants.first().url)

        val media = """
            #EXTM3U
            #EXT-X-TARGETDURATION:10
            #EXTINF:9.0,
            seg0.ts
            #EXTINF:9.0,
            seg1.ts
            #EXT-X-ENDLIST
        """.trimIndent()
        val mp = M3u8Parser.parse(media, "https://cdn.example.com/live/high/playlist.m3u8")
        assertFalse(mp.isMaster)
        val info = mp.media!!
        assertEquals(2, info.segments.size)
        assertEquals(18.0, info.totalDurationSec)
        assertFalse(info.encrypted)
        assertFalse(info.isLive)
        assertEquals("https://cdn.example.com/live/high/seg0.ts", info.segments[0].url)
    }

    @Test
    fun resolveRelativeUrls() {
        assertEquals(
            "https://a.com/x/seg.ts",
            M3u8Parser.resolve("https://a.com/x/p.m3u8", "seg.ts"),
        )
        assertEquals(
            "https://a.com/seg.ts",
            M3u8Parser.resolve("https://a.com/x/p.m3u8", "/seg.ts"),
        )
        assertEquals(
            "https://b.com/seg.ts",
            M3u8Parser.resolve("https://a.com/p.m3u8", "https://b.com/seg.ts"),
        )
    }

    @Test
    fun multiThreadPlainDownloadWritesOrderedBytes() {
        val content = ByteArray(1000) { (it % 251).toByte() }
        val store = java.util.concurrent.ConcurrentHashMap<String, MutableList<Pair<Long, ByteArray>>>()
        val platform = object : DownloadPlatform {
            override fun defaultDownloadDir() = "/downloads"
            override suspend fun fetchText(url: String) = error("not used")
            override suspend fun probeLength(url: String) = content.size.toLong()
            override suspend fun fetchRange(url: String, start: Long, end: Long): ByteArray =
                content.copyOfRange(start.toInt(), end.toInt() + 1)
            override suspend fun fetchAll(url: String) = content
            override fun createOrTruncate(path: String, size: Long): Boolean {
                store[path] = java.util.Collections.synchronizedList(mutableListOf())
                return true
            }
            override fun writeAt(path: String, offset: Long, data: ByteArray): Boolean {
                store.getOrPut(path) { java.util.Collections.synchronizedList(mutableListOf()) }.add(offset to data)
                return true
            }
            override fun appendBytes(path: String, data: ByteArray) = true
            override fun readBytes(path: String) = null
            override fun mkdirs(path: String) = true
            override fun deleteRecursive(path: String) {}
        }
        val parentJob = SupervisorJob()
        val scope = CoroutineScope(parentJob + Dispatchers.Default)
        val engine = DownloadEngine(platform, scope)
        val task = engine.start("https://a.com/file.bin", "/downloads", threads = 4)
        var snapshot = engine.getProgress(task.taskId)
        var attempts = 0
        while (snapshot?.status != DownloadStatus.Done &&
            snapshot?.status != DownloadStatus.Error && attempts < 500
        ) {
            Thread.sleep(10)
            snapshot = engine.getProgress(task.taskId)
            attempts++
        }
        assertEquals(DownloadStatus.Done, snapshot?.status, "message=${snapshot?.message}, downloaded=${snapshot?.downloaded}, total=${snapshot?.total}")
        assertEquals(100, snapshot?.percent)
        val writes = store["/downloads/file.bin"]!!.sortedBy { it.first }
        val rebuilt = ByteArray(content.size)
        for ((offset, data) in writes) data.copyInto(rebuilt, offset.toInt())
        assertTrue(content.contentEquals(rebuilt))
        parentJob.cancel()
    }
}
