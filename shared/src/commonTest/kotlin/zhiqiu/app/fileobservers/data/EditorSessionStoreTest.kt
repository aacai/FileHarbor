package zhiqiu.app.fileobservers.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.EditorSession
import zhiqiu.codeeditor.text.LineSeparator
import zhiqiu.codeeditor.text.SelectionRange

/**
 * 编辑器会话存储的纯策略与编解码。
 *
 * `EditorSessionStore` 本体只是把这些结果读写进 Room 键值表（与 [LanChatStore] 同一惯例），
 * 会丢东西的是策略与编码，所以测这两处。
 */
class EditorSessionStoreTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = false
    }

    private fun roundTrip(session: EditorSession): EditorSession {
        val entry = EditorSessionPolicyCodec.encode("file!/x.txt", session, draft = null, savedAt = 1L)
        val restored = EditorSessionPolicyCodec.decode(EditorSessionPolicyCodec.encodeAll(mapOf("file!/x.txt" to entry), json), json)
        return EditorSessionPolicyCodec.toSession(restored.getValue("file!/x.txt"))
    }

    @Test
    fun aStoredSessionRoundTripsThroughJson() {
        val session =
            EditorSession(
                cursorLine = 120,
                cursorColumn = 7,
                selection = SelectionRange(120, 7, 133, 2),
                collapsedFoldStarts = setOf(10, 88),
                language = EditorLanguage.JSON,
                lineSeparator = LineSeparator.CRLF,
                fileName = "AndroidManifest.xml",
                lineCount = 400,
            )

        val back = roundTrip(session)

        assertEquals(session, back, "存进去和取出来必须是同一个会话")
    }

    @Test
    fun aColumnarSelectionRoundTripsThroughJson() {
        val session =
            EditorSession(
                cursorLine = 4,
                cursorColumn = 2,
                selection = SelectionRange(1, 2, 4, 2, columnar = true),
                lineCount = 40,
            )

        val back = roundTrip(session)

        assertEquals(session, back, "盒选区不能退化成普通选区")
        assertEquals(true, back.selection?.columnar)
    }

    @Test
    fun aSelectionWrittenBeforeColumnarExistedStillDecodes() {
        // 升级前落盘的 JSON 没有 columnar 字段，缺省必须按线性选区读回来而不是整条作废
        val raw =
            """[{"documentId":"file!/x.txt","selection":{"startLine":3,"startCol":0,"endLine":6,"endCol":9}}]"""

        val entry = EditorSessionPolicyCodec.decode(raw, json).getValue("file!/x.txt")
        val session = EditorSessionPolicyCodec.toSession(entry)

        assertEquals(SelectionRange(3, 0, 6, 9), session.selection)
    }

    @Test
    fun anUnknownLanguageNameIsTreatedAsUnsetNotCorrupt() {
        // 库升级后删掉某个模式：不能让整条会话作废，位置照样要回来
        val entry =
            EditorSessionEntry(
                documentId = "file!/a.txt",
                cursorLine = 42,
                language = "COBOL",
                lineSeparator = "CRLF3",
            )

        val session = EditorSessionPolicyCodec.toSession(entry)

        assertEquals(42, session.cursorLine)
        assertNull(session.language)
        assertNull(session.lineSeparator)
    }

    @Test
    fun aCorruptBlobDecodesToEmptyInsteadOfThrowing() {
        assertTrue(EditorSessionPolicyCodec.decode("{ not json", json).isEmpty())
        assertTrue(EditorSessionPolicyCodec.decode("", json).isEmpty())
    }

    @Test
    fun anOversizedDraftIsDroppedButThePositionStays() {
        val big = "x".repeat(EditorSessionPolicy.MAX_DRAFT_CHARS + 1)
        val entry =
            EditorSessionEntry(
                documentId = "file!/huge.log",
                cursorLine = 90_000,
                lineCount = 120_000,
                draft = big,
            )

        val kept = EditorSessionPolicy.sanitize(entry)

        assertNull(kept.draft, "超上限的草稿不写进设置表")
        assertEquals(90_000, kept.cursorLine, "位置比正文值钱，必须留下")
    }

    @Test
    fun aDraftRightAtTheLimitIsKept() {
        // 对照组：恰好等于上限的草稿必须照常保留，证明丢弃来自「超限」而不是「非空」
        val entry =
            EditorSessionEntry(
                documentId = "file!/log",
                draft = "x".repeat(EditorSessionPolicy.MAX_DRAFT_CHARS),
            )

        assertNotNull(EditorSessionPolicy.sanitize(entry).draft)
    }

    @Test
    fun onlyTheNewestSessionsSurvive() {
        val total = EditorSessionPolicy.MAX_SESSIONS + 10
        val entries =
            (0 until total).associate { index ->
                val id = "doc$index"
                id to EditorSessionEntry(documentId = id, cursorLine = index, savedAt = index.toLong())
            }

        val pruned = EditorSessionPolicy.prune(entries)

        assertEquals(EditorSessionPolicy.MAX_SESSIONS, pruned.size)
        assertNull(pruned["doc0"], "最久没打开的先淘汰")
        assertNotNull(pruned["doc${total - 1}"])
        assertEquals(total - 1, pruned.getValue("doc${total - 1}").cursorLine)
    }

    @Test
    fun apkXmlKeysOnTheEntryNotTheTempPath() {
        // 每次解压换一个临时文件名，会话必须是同一个：否则「上次看到哪」永远追不上
        val first = EditorDocuments.file("/tmp/a/AndroidManifest.xml", "/app.apk", "AndroidManifest.xml")
        val second = EditorDocuments.file("/tmp/z/AndroidManifest.xml", "/app.apk", "AndroidManifest.xml")
        val otherEntry = EditorDocuments.file("/tmp/a/strings.xml", "/app.apk", "res/values/strings.xml")

        assertEquals(first, second)
        assertTrue(first != otherEntry)
        assertEquals("file!/etc/hosts", EditorDocuments.file("/etc/hosts"))
    }

    @Test
    fun differentGeneratedDocumentsNeverShareAKey() {
        assertEquals(
            EditorDocuments.smali("/a.dex", "Lcom/Foo;"),
            EditorDocuments.smali("/a.dex", "Lcom/Foo;"),
            "同类同dex 必须命中同一会话",
        )
        assertTrue(
            EditorDocuments.smali("/a.dex", "Lcom/Foo;") != EditorDocuments.smali("/b.dex", "Lcom/Foo;"),
            "同名类来自不同 dex 不能串档",
        )
        assertTrue(
            EditorDocuments.arsc("/a.arsc", 127, "string") != EditorDocuments.arsc("/a.arsc", 127, "color"),
            "同一资源表里不同 type 各自成档",
        )
        assertTrue(
            EditorDocuments.java("/a.dex", "Lcom/Foo;", "jadx", "fallback") !=
                EditorDocuments.java("/a.dex", "Lcom/Foo;", "jadx", "fast"),
            "反编译模式不同，内容不同，会话也不同",
        )
    }

    @Test
    fun aSavedSessionLeavesNoStaleDraft() {
        val live =
            EditorSessionPolicyCodec.encode(
                documentId = "file!/notes.txt",
                session = EditorSession(cursorLine = 3, lineCount = 5),
                draft = "改到一半",
                savedAt = 100L,
            )
        val afterSave =
            EditorSessionPolicyCodec.encode(
                documentId = "file!/notes.txt",
                session = EditorSession(cursorLine = 3, lineCount = 5),
                draft = null,
                savedAt = 200L,
            )

        val map = EditorSessionPolicyCodec.decode(EditorSessionPolicyCodec.encodeAll(mapOf(live.documentId to live), json), json)
        assertEquals("改到一半", map.getValue("file!/notes.txt").draft)

        val replaced = map + (afterSave.documentId to afterSave)
        assertNull(replaced.getValue("file!/notes.txt").draft, "存盘后离开不能再带上旧草稿")
        assertEquals(200L, replaced.getValue("file!/notes.txt").savedAt)
    }
}
