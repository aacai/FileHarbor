package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NativeEditorViewModelTest {

    private lateinit var viewModel: NativeEditorViewModel
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = NativeEditorViewModel()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialState() = runTest {
        val state = viewModel.state.value
        assertEquals(0, state.cursorLine)
        assertEquals(0, state.cursorColumn)
        assertEquals(EditorLanguage.PlainText, state.language)
        assertFalse(state.isModified)
        assertEquals(14, state.fontSize)
        assertEquals(4, state.tabSize)
        assertFalse(state.isWordWrap)
    }

    @Test
    fun testContentChanged() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("new content"))

        val state = viewModel.state.value
        assertEquals("new content", state.content.getText())
        assertTrue(state.isModified)
    }

    @Test
    fun testCursorMoved() = runTest {
        viewModel.onEvent(NativeEditorEvent.CursorMoved(5, 10))

        val state = viewModel.state.value
        assertEquals(5, state.cursorLine)
        assertEquals(10, state.cursorColumn)
    }

    @Test
    fun testLanguageChanged() = runTest {
        viewModel.onEvent(NativeEditorEvent.LanguageChanged(EditorLanguage.Kotlin))

        val state = viewModel.state.value
        assertEquals(EditorLanguage.Kotlin, state.language)
    }

    @Test
    fun testToggleWordWrap() = runTest {
        assertFalse(viewModel.state.value.isWordWrap)

        viewModel.onEvent(NativeEditorEvent.ToggleWordWrap)
        assertTrue(viewModel.state.value.isWordWrap)

        viewModel.onEvent(NativeEditorEvent.ToggleWordWrap)
        assertFalse(viewModel.state.value.isWordWrap)
    }

    @Test
    fun testFontSizeChanged() = runTest {
        viewModel.onEvent(NativeEditorEvent.FontSizeChanged(16))

        val state = viewModel.state.value
        assertEquals(16, state.fontSize)
    }

    @Test
    fun testTabSizeChanged() = runTest {
        viewModel.onEvent(NativeEditorEvent.TabSizeChanged(2))

        val state = viewModel.state.value
        assertEquals(2, state.tabSize)
    }

    @Test
    fun testUndoRedo() = runTest {
        // 初始内容
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1"))

        // 修改内容
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line2"))
        assertEquals("line2", viewModel.state.value.content.getText())

        // 撤销
        viewModel.onEvent(NativeEditorEvent.Undo)
        assertEquals("line1", viewModel.state.value.content.getText())

        // 重做
        viewModel.onEvent(NativeEditorEvent.Redo)
        assertEquals("line2", viewModel.state.value.content.getText())
    }

    @Test
    fun testSearchQueryChanged() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("hello world hello"))
        viewModel.onEvent(NativeEditorEvent.SearchQueryChanged("hello"))

        val state = viewModel.state.value
        assertEquals("hello", state.searchQuery)
        assertEquals(2, state.searchMatches.size)
    }

    @Test
    fun testLineContentChanged() = runTest {
        // 先加载多行内容
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1\nline2\nline3"))

        // 单行编辑：修改第 1 行
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(1, "modified"))

        val state = viewModel.state.value
        assertEquals("line1\nmodified\nline3", state.content.getText())
        assertEquals("modified", state.content.getLine(1))
        assertTrue(state.isModified)
    }

    @Test
    fun testLineContentChangedUpdatesHighlightVersion() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("fun main() {}"))
        val versionBefore = viewModel.state.value.highlightVersion

        viewModel.onEvent(NativeEditorEvent.LineContentChanged(0, "fun test() {}"))

        val versionAfter = viewModel.state.value.highlightVersion
        assertTrue(versionAfter > versionBefore, "highlightVersion should increment")
    }

    @Test
    fun testLineContentChangedUndo() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1\nline2"))

        // 单行编辑
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(1, "modified"))
        assertEquals("line1\nmodified", viewModel.state.value.content.getText())

        // 撤销
        viewModel.onEvent(NativeEditorEvent.Undo)
        assertEquals("line1\nline2", viewModel.state.value.content.getText())
    }

    @Test
    fun testLineContentChangedPreservesOtherLines() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("a\nb\nc\nd\ne"))

        viewModel.onEvent(NativeEditorEvent.LineContentChanged(2, "C"))

        val content = viewModel.state.value.content
        assertEquals("a", content.getLine(0))
        assertEquals("b", content.getLine(1))
        assertEquals("C", content.getLine(2))
        assertEquals("d", content.getLine(3))
        assertEquals("e", content.getLine(4))
    }

    @Test
    fun testHighlightCacheRebuiltOnLanguageChange() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("fun main() {}"))
        val cacheSizeBefore = viewModel.highlightCache.size

        viewModel.onEvent(NativeEditorEvent.LanguageChanged(EditorLanguage.Java))

        val cacheSizeAfter = viewModel.highlightCache.size
        assertEquals(cacheSizeBefore, cacheSizeAfter, "Cache should be rebuilt with same size")
    }

    @Test
    fun testHighlightCacheRebuiltOnContentChange() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("fun a()\nfun b()"))
        assertEquals(2, viewModel.highlightCache.size)

        viewModel.onEvent(NativeEditorEvent.ContentChanged("only one line"))
        assertEquals(1, viewModel.highlightCache.size)
    }

    @Test
    fun testLineContentChangedUpdatesHighlightCache() = runTest {
        // 先切换到 Kotlin 语言（默认 PlainText 没有字符串规则）
        viewModel.onEvent(NativeEditorEvent.LanguageChanged(EditorLanguage.Kotlin))
        viewModel.onEvent(NativeEditorEvent.ContentChanged("val a = 1\nval b = 2"))

        viewModel.onEvent(NativeEditorEvent.LineContentChanged(1, "val b = \"string\""))

        val tokensAfter = viewModel.highlightCache.getTokens(1)
        // 修改后应该有字符串 token
        assertTrue(tokensAfter.any { it.type == TokenType.String }, "Should have string token after edit")
    }
}
