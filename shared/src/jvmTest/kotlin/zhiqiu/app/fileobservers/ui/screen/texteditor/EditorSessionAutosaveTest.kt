package zhiqiu.app.fileobservers.ui.screen.texteditor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import zhiqiu.codeeditor.EditorLanguage
import zhiqiu.codeeditor.EditorSession
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorViewModel

/**
 * 会话自动保存管线的行为验证：什么时候该落盘、什么时候必须闭嘴。
 *
 * 只测流本身（[sessionWrites]），不碰 `EditorSessionStore`——后者在桌面端会写进真实的
 * `~/.fileobservers/settings.db`，测试不该污染用户数据。存储策略与编解码见 `EditorSessionStoreTest`。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorSessionAutosaveTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: NativeEditorViewModel
    private val writes = mutableListOf<SessionWrite>()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel =
            NativeEditorViewModel(
                defaultDispatcher = testDispatcher,
                ioDispatcher = testDispatcher,
            )
        writes.clear()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** 等过停笔去抖窗口并跑完落盘。 */
    private fun kotlinx.coroutines.test.TestScope.settle() {
        advanceTimeBy(2_500)
        advanceUntilIdle()
    }

    /** 订阅待落盘的内容；顺序与屏幕一致：载入指令已经发出，[enabled] 随即置真。 */
    private fun TestScope.collectWrites(
        documentId: String = DEFAULT_ID,
        persistDraft: Boolean = true,
    ) {
        backgroundScope.launch(testDispatcher) {
            sessionWrites(viewModel, documentId, persistDraft).toList(writes)
        }
    }

    @Test
    fun cursorMoveIsWrittenOnlyAfterTheDebounceSettles() =
        runTest {
            viewModel.loadContent("alpha\nbeta\ngamma\n", "A.txt", EditorLanguage.PlainText)
            advanceUntilIdle()
            collectWrites()

            viewModel.onEvent(NativeEditorEvent.CursorMoved(2, 3))
            advanceTimeBy(1_400)
            assertTrue(writes.isEmpty(), "停笔没超过去抖窗口不该落盘")

            advanceTimeBy(400)
            assertEquals(1, writes.size, "一次移动只写一次")
            val session = writes.single().session
            assertEquals(2, session.cursorLine)
            assertEquals(3, session.cursorColumn)
            assertEquals(4, session.lineCount, "会话带上文档规模，供重开时校验")
            assertNull(writes.single().draft, "没改过内容就不该有草稿")
        }

    @Test
    fun typingJitterCollapsesIntoTheLastPosition() =
        runTest {
            viewModel.loadContent("a\nb\nc\nd\n", "C.txt", EditorLanguage.PlainText)
            advanceUntilIdle()
            collectWrites()

            viewModel.onEvent(NativeEditorEvent.CursorMoved(1, 0))
            advanceTimeBy(1_400)
            viewModel.onEvent(NativeEditorEvent.CursorMoved(2, 0))
            advanceTimeBy(1_400)
            viewModel.onEvent(NativeEditorEvent.CursorMoved(3, 1))
            advanceTimeBy(2_000)

            assertEquals(1, writes.size, "跟手中途不写，只落最后停下的位置")
            assertEquals(3, writes.single().session.cursorLine)
            assertEquals(1, writes.single().session.cursorColumn)
        }

    @Test
    fun anInFlightLoadNeverReachesStorage() =
        runTest {
            // 发出载入指令即置 loading：此时文档是空的，采到的会话会把上次位置覆盖成第 0 行
            viewModel.loadContent("alpha\nbeta\n", "B.txt", EditorLanguage.PlainText)
            collectWrites()
            advanceTimeBy(100)
            assertTrue(writes.isEmpty(), "装载刚结束仍要等停笔，不该立刻落盘")

            settle()
            assertEquals(1, writes.size)
            assertTrue(writes.all { it.session.lineCount == 3 }, "落盘的必须是真文档，不是空壳")
            assertEquals("B.txt", writes.single().session.fileName)
        }

    @Test
    fun foldsArePartOfTheSnapshot() =
        runTest {
            viewModel.loadContent(
                "fun a() {\n  x\n}\nfun b() {\n  y\n}\n",
                "D.kt",
                EditorLanguage.Kotlin,
            )
            advanceUntilIdle()
            collectWrites()

            viewModel.onEvent(NativeEditorEvent.ToggleFold(0))
            settle()

            assertEquals(setOf(0), writes.last().session.collapsedFoldStarts)
        }

    @Test
    fun anUnsavedEditCarriesItsDraft() =
        runTest {
            viewModel.loadContent("alpha\nbeta\n", "E.txt", EditorLanguage.PlainText)
            advanceUntilIdle()
            collectWrites()

            viewModel.onEvent(NativeEditorEvent.LineContentChanged(1, "beta changed"))
            settle()

            assertTrue(viewModel.state.value.isModified)
            assertEquals("alpha\nbeta changed\n", writes.last().draft, "未保存改动要整份带走")
        }

    @Test
    fun generatedDocumentsKeepPositionButDropTheDraft() =
        runTest {
            // smali / 反编译 / ARSC 生成内容另有真相来源，只记「上次看到哪」
            viewModel.loadContent(
                "alpha\nbeta\n",
                "Dump.smali",
                EditorLanguage.Smali,
                readOnly = true,
            )
            advanceUntilIdle()
            collectWrites(persistDraft = false)

            viewModel.onEvent(NativeEditorEvent.LineContentChanged(1, "beta changed"))
            viewModel.onEvent(NativeEditorEvent.CursorMoved(1, 4))
            settle()

            assertNull(writes.last().draft, "生成内容不抄草稿")
            assertEquals(1, writes.last().session.cursorLine, "位置照样要记")
            assertEquals(4, writes.last().session.cursorColumn)
        }

    @Test
    fun aReadOnlyDocumentNeverProducesADraft() =
        runTest {
            viewModel.loadContent("alpha\nbeta\n", "R.txt", EditorLanguage.PlainText, readOnly = true)
            advanceUntilIdle()
            collectWrites(persistDraft = true)

            viewModel.onEvent(NativeEditorEvent.CursorMoved(1, 2))
            settle()

            assertNull(writes.last().draft)
            assertEquals(1, writes.last().session.cursorLine)
        }

    @Test
    fun aRestoredDraftIsWrittenBackSoItDoesNotLapse() =
        runTest {
            val file = File.createTempFile("autosave-draft", ".txt")
            try {
                file.writeText("alpha\nbeta\n")
                viewModel.loadDraft(
                    draftText = "alpha\nbeta changed\n",
                    filePath = file.absolutePath,
                    session =
                        EditorSession(
                            cursorLine = 1,
                            cursorColumn = 5,
                            fileName = file.name,
                        ),
                )
                advanceUntilIdle()
                collectWrites(documentId = "file!${file.absolutePath}")
                settle()

                val write = writes.last()
                assertEquals("file!${file.absolutePath}", write.documentId)
                assertEquals(
                    "alpha\nbeta changed\n",
                    write.draft,
                    "重开后的未保存改动不能在下一次落盘时被清掉",
                )
                assertEquals(1, write.session.cursorLine)
            } finally {
                file.delete()
            }
        }

    @Test
    fun aFailedLoadWritesNothing() =
        runTest {
            val missing = File(tempDir(), "definitely-not-here.txt").absolutePath
            collectWrites(documentId = "file!$missing")
            viewModel.onEvent(NativeEditorEvent.LoadFile(missing))
            settle()

            assertNotNull(viewModel.state.value.error, "载入失败要留下错误态")
            assertTrue(writes.isEmpty(), "错误态下不该往会话里写空文档")
        }

    private fun tempDir(): String = System.getProperty("java.io.tmpdir")
}

private const val DEFAULT_ID = "file!/tmp/a.txt"
