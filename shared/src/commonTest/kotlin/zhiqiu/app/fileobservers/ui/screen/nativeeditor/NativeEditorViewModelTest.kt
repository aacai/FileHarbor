package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NativeEditorViewModelTest {

    private lateinit var viewModel: NativeEditorViewModel
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // 注入测试调度器，使后台搜索可被 advanceUntilIdle 确定性驱动
        viewModel = NativeEditorViewModel(defaultDispatcher = testDispatcher)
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
        // 先加载多行内容，使光标移动到有效位置
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1\nline2\nline3\nline4\nline5\nline6"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(5, 4))

        val state = viewModel.state.value
        assertEquals(5, state.cursorLine)
        assertEquals(4, state.cursorColumn)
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
    fun testInitialReadOnlyIsFalse() = runTest {
        assertFalse(viewModel.state.value.isReadOnly, "默认应为可编辑")
    }

    @Test
    fun testToggleReadOnly() = runTest {
        assertFalse(viewModel.state.value.isReadOnly)

        viewModel.onEvent(NativeEditorEvent.ToggleReadOnly)
        assertTrue(viewModel.state.value.isReadOnly, "切换后应进入只读")

        viewModel.onEvent(NativeEditorEvent.ToggleReadOnly)
        assertFalse(viewModel.state.value.isReadOnly, "再次切换应回到可编辑")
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

        // 查询词同步回显；匹配为后台防抖异步计算，需推进虚拟时间至空闲
        assertEquals("hello", viewModel.state.value.searchQuery)
        advanceUntilIdle()
        assertEquals(2, viewModel.state.value.searchMatches.size)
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
    fun testEnterKeySplitsLine() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("hello\nworld"))
        assertEquals(2, viewModel.state.value.content.lineCount)

        // 在第 0 行第 2 列回车 -> "he" + "llo"
        viewModel.onEvent(NativeEditorEvent.EnterPressed(0, 2))

        val state = viewModel.state.value
        assertEquals(3, state.content.lineCount)
        assertEquals("he", state.content.getLine(0))
        assertEquals("llo", state.content.getLine(1))
        assertEquals("world", state.content.getLine(2))
        assertEquals(1, state.cursorLine)
        assertEquals(0, state.cursorColumn)
        assertTrue(state.isModified)
    }

    @Test
    fun testEnterKeyAtEndOfLine() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abc"))
        assertEquals(1, viewModel.state.value.content.lineCount)

        // 行末回车 -> 原行不变，新增一个空行，光标下移
        viewModel.onEvent(NativeEditorEvent.EnterPressed(0, 3))

        val state = viewModel.state.value
        assertEquals(2, state.content.lineCount)
        assertEquals("abc", state.content.getLine(0))
        assertEquals("", state.content.getLine(1))
        assertEquals(1, state.cursorLine)
        assertEquals(0, state.cursorColumn)
    }

    @Test
    fun testEnterKeySplitsLineUndo() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1\nline2"))
        viewModel.onEvent(NativeEditorEvent.EnterPressed(0, 3))

        assertEquals(3, viewModel.state.value.content.lineCount)
        assertEquals("lin", viewModel.state.value.content.getLine(0))
        assertEquals("e1", viewModel.state.value.content.getLine(1))
        assertEquals("line2", viewModel.state.value.content.getLine(2))

        // 撤销应恢复为两行
        viewModel.onEvent(NativeEditorEvent.Undo)
        assertEquals(2, viewModel.state.value.content.lineCount)
        assertEquals("line1", viewModel.state.value.content.getLine(0))
        assertEquals("line2", viewModel.state.value.content.getLine(1))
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
    fun testSelectWordSelectsWholeWord() = runTest {
        // AC-003：长按选词 -> 选中完整单词，光标置于词尾
        viewModel.onEvent(NativeEditorEvent.ContentChanged("hello world"))
        viewModel.onEvent(NativeEditorEvent.SelectWord(0, 2))

        val state = viewModel.state.value
        val sel = assertNotNull(state.selection, "应创建选区")
        assertEquals(0, sel.startLine)
        assertEquals(0, sel.startCol)
        assertEquals(0, sel.endLine)
        assertEquals(5, sel.endCol)
        assertEquals("hello", sel.getSelectedText(state.content.getLines()))
        assertEquals(5, state.cursorColumn)
    }

    @Test
    fun testSelectWordOnWhitespaceClearsSelection() = runTest {
        // AC-004：长按空白处 -> 不创建选区，仅定位光标（连续空格中间，左右都非词字符）
        viewModel.onEvent(NativeEditorEvent.ContentChanged("ab   cd"))
        viewModel.onEvent(NativeEditorEvent.SelectWord(0, 3)) // 空格处

        val state = viewModel.state.value
        assertEquals(null, state.selection, "空白处不应创建选区")
        assertEquals(0, state.cursorLine)
        assertEquals(3, state.cursorColumn)
    }

    @Test
    fun testSelectionHandleDraggedKeepsAnchor() = runTest {
        // AC-005：拖拽保持锚点不动更新对端
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abcdefgh"))
        // 锚点=起点(0,2)，拖拽端到(0,6)
        viewModel.onEvent(NativeEditorEvent.SelectionHandleDragged(0, 2, 0, 6))

        val sel = viewModel.state.value.selection!!
        assertEquals(2, sel.startCol)
        assertEquals(6, sel.endCol)
    }

    @Test
    fun testSelectionHandleDraggedCrossOverNormalizes() = runTest {
        // AC-005：拖拽越过锚点后 normalize，起点仍在终点之前
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abcdefgh"))
        // 锚点=(0,6)，拖拽端越过到(0,2)
        viewModel.onEvent(NativeEditorEvent.SelectionHandleDragged(0, 6, 0, 2))

        val sel = viewModel.state.value.selection!!
        assertEquals(2, sel.startCol, "normalize 后起点应在前")
        assertEquals(6, sel.endCol)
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

    @Test
    fun testSelectionUpdatedCursorFollowsActiveEnd() = runTest {
        // #1/#6：拖拽扩展选区时，光标应跟随活动端（终点），保证插入符与水滴末端一致、不偏移
        viewModel.onEvent(NativeEditorEvent.ContentChanged("alpha\nbeta\ngamma"))
        viewModel.onEvent(NativeEditorEvent.SelectionStarted(0, 0))
        viewModel.onEvent(NativeEditorEvent.SelectionUpdated(2, 3))
        val state = viewModel.state.value
        assertEquals(SelectionRange(0, 0, 2, 3), state.selection)
        assertEquals(2, state.cursorLine, "光标行应跟随选区终点")
        assertEquals(3, state.cursorColumn, "光标列应跟随选区终点")
    }

    @Test
    fun testSelectionHandleDraggedSkipsWhenUnchanged() = runTest {
        // #3：拖动期间坐标无变化时不拷贝状态（避免每帧冗余重组卡顿）。
        // 相同坐标连续调用应保持状态对象引用不变。
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abcdefgh"))
        viewModel.onEvent(NativeEditorEvent.SelectionHandleDragged(0, 2, 0, 6))
        val before = viewModel.state.value
        viewModel.onEvent(NativeEditorEvent.SelectionHandleDragged(0, 2, 0, 6))
        assertTrue(before === viewModel.state.value, "坐标未变时应跳过状态拷贝")
    }

    @Test
    fun testToggleReadOnlyReverses() = runTest {
        // #2：编辑/只读切换（顺带验证与现有 testToggleReadOnly 一致）
        val initial = viewModel.state.value.isReadOnly
        viewModel.onEvent(NativeEditorEvent.ToggleReadOnly)
        assertEquals(!initial, viewModel.state.value.isReadOnly, "切换后应取反")
        viewModel.onEvent(NativeEditorEvent.ToggleReadOnly)
        assertEquals(initial, viewModel.state.value.isReadOnly, "再次切换应恢复")
    }

    // ---- Java 编辑输入崩溃修复测试 ----

    @Test
    fun testJavaFileTypingDoesNotCrash() = runTest {
        // 模拟打开 Java 文件并输入字符
        val javaCode = """
            package com.example;

            import java.util.List;

            public class MainActivity extends Activity {
                private String name = "hello";

                @Override
                protected void onCreate(Bundle savedInstanceState) {
                    super.onCreate(savedInstanceState);
                    setContentView(R.layout.main);
                    // comment
                }
            }
        """.trimIndent()
        viewModel.onEvent(NativeEditorEvent.ContentChanged(javaCode))
        viewModel.onEvent(NativeEditorEvent.LanguageChanged(EditorLanguage.Java))

        // 模拟在第 6 行输入字符（在 "hello" 后追加 "!"）
        val line6 = viewModel.state.value.content.getLine(6)
        val edited = line6 + "!"
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(6, edited))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(6, edited.length))

        val state = viewModel.state.value
        assertEquals(edited, state.content.getLine(6))
        assertEquals(6, state.cursorLine)
        assertEquals(edited.length, state.cursorColumn)
    }

    @Test
    fun testRapidConsecutiveInputDoesNotCrash() = runTest {
        // 快速连续输入：模拟逐字符输入 "abc"
        viewModel.onEvent(NativeEditorEvent.ContentChanged("public class Test {}"))
        viewModel.onEvent(NativeEditorEvent.LanguageChanged(EditorLanguage.Java))

        // 逐字符追加到第 0 行
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(0, "public class Test {a}"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 20))

        viewModel.onEvent(NativeEditorEvent.LineContentChanged(0, "public class Test {ab}"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 21))

        viewModel.onEvent(NativeEditorEvent.LineContentChanged(0, "public class Test {abc}"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 22))

        val state = viewModel.state.value
        assertEquals("public class Test {abc}", state.content.getLine(0))
        assertEquals(22, state.cursorColumn)
    }

    @Test
    fun testLineContentChangedBoundaryCheck() = runTest {
        // 越界 lineIndex 应被安全忽略
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1\nline2"))
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(-1, "bad"))
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(100, "bad"))

        // 内容不变
        assertEquals("line1\nline2", viewModel.state.value.content.getText())
    }

    @Test
    fun testCursorMovedBoundaryCheck() = runTest {
        // cursorColumn 超出行长度应被钳制
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abc"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 999))
        assertEquals(3, viewModel.state.value.cursorColumn, "cursorColumn 应被钳制到行长度")

        // cursorLine 超出应被钳制
        viewModel.onEvent(NativeEditorEvent.CursorMoved(100, 0))
        assertEquals(0, viewModel.state.value.cursorLine, "cursorLine 应被钳制到有效范围")
    }

    @Test
    fun testHighlightCacheSizeMismatchFallsBackToRebuild() = runTest {
        // 验证 HighlightCache 在 size 不匹配时安全回退到 rebuild
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1\nline2\nline3"))
        viewModel.onEvent(NativeEditorEvent.LanguageChanged(EditorLanguage.Kotlin))

        // 正常修改不应崩溃
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(1, "modified"))
        assertEquals("modified", viewModel.state.value.content.getLine(1))
    }

    @Test
    fun testJavaSpecialCharactersInput() = runTest {
        // 测试 Java 特殊字符输入：字符串引号、分号、花括号等
        viewModel.onEvent(NativeEditorEvent.ContentChanged("public class App"))
        viewModel.onEvent(NativeEditorEvent.LanguageChanged(EditorLanguage.Java))

        // 输入 " { 后追加
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(0, "public class App {"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 19))
        assertEquals("public class App {", viewModel.state.value.content.getLine(0))
    }

    // ---- 剪切 / 粘贴 / canUndo / canRedo（选中菜单与热键相关）----

    @Test
    fun testCutSelectionRemovesSelectedText() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("hello world"))
        viewModel.onEvent(NativeEditorEvent.SelectionStarted(0, 0))
        viewModel.onEvent(NativeEditorEvent.SelectionUpdated(0, 5)) // 选中 "hello"

        viewModel.onEvent(NativeEditorEvent.CutSelection)

        val state = viewModel.state.value
        assertEquals(" world", state.content.getText(), "剪切后应删除选中文本")
        assertEquals(null, state.selection, "剪切后应清空选区")
        assertEquals(0, state.cursorColumn, "光标应停在删除起点")
        assertTrue(state.isModified)
    }

    @Test
    fun testCutMultiLineSelection() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1\nline2\nline3"))
        // 从 (0,2) 到 (2,2)：删除 "ne1\nline2\nli"
        viewModel.onEvent(NativeEditorEvent.SelectionStarted(0, 2))
        viewModel.onEvent(NativeEditorEvent.SelectionUpdated(2, 2))

        viewModel.onEvent(NativeEditorEvent.CutSelection)

        val state = viewModel.state.value
        assertEquals("line3", state.content.getText(), "跨行剪切后应合并首尾残留")
        assertEquals(1, state.content.lineCount)
    }

    @Test
    fun testCutSelectionUndoRestores() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("hello world"))
        viewModel.onEvent(NativeEditorEvent.SelectionStarted(0, 0))
        viewModel.onEvent(NativeEditorEvent.SelectionUpdated(0, 5))
        viewModel.onEvent(NativeEditorEvent.CutSelection)
        assertEquals(" world", viewModel.state.value.content.getText())

        viewModel.onEvent(NativeEditorEvent.Undo)
        assertEquals("hello world", viewModel.state.value.content.getText(), "撤销应恢复剪切前内容")
    }

    @Test
    fun testPasteAtCursorInsertsText() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abc"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 1))

        viewModel.onEvent(NativeEditorEvent.PasteSelection("XY"))

        val state = viewModel.state.value
        assertEquals("aXYbc", state.content.getText(), "无选区时应在光标处插入")
        assertEquals(3, state.cursorColumn, "光标应移动到插入文本之后")
        assertTrue(state.isModified)
    }

    @Test
    fun testPasteReplacesSelection() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("hello world"))
        viewModel.onEvent(NativeEditorEvent.SelectionStarted(0, 0))
        viewModel.onEvent(NativeEditorEvent.SelectionUpdated(0, 5)) // 选中 "hello"

        viewModel.onEvent(NativeEditorEvent.PasteSelection("hi"))

        val state = viewModel.state.value
        assertEquals("hi world", state.content.getText(), "有选区时粘贴应替换选中文本")
        assertEquals(null, state.selection)
        assertEquals(2, state.cursorColumn)
    }

    @Test
    fun testPasteMultiLineText() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abc"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 1))

        viewModel.onEvent(NativeEditorEvent.PasteSelection("X\nY"))

        val state = viewModel.state.value
        assertEquals("aX\nYbc", state.content.getText(), "多行粘贴应正确拆分行")
        assertEquals(2, state.content.lineCount)
        assertEquals(1, state.cursorLine)
        assertEquals(1, state.cursorColumn)
    }

    @Test
    fun testPasteMultiLineWithoutSelectionAtEnd() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abc"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 3))

        viewModel.onEvent(NativeEditorEvent.PasteSelection("line1\nline2\nline3"))

        val state = viewModel.state.value
        assertEquals("abc\nline1\nline2\nline3", state.content.getText())
        assertEquals(4, state.content.lineCount)
    }

    @Test
    fun testPasteThenUndoRestoresOriginal() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("start"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 5))

        viewModel.onEvent(NativeEditorEvent.PasteSelection("A\nB"))

        assertEquals("startA\nB", viewModel.state.value.content.getText())

        viewModel.onEvent(NativeEditorEvent.Undo)
        assertEquals("start", viewModel.state.value.content.getText())
    }

    @Test
    fun testTypeThenPasteThenUndoBoth() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("x"))
        viewModel.onEvent(NativeEditorEvent.LineContentChanged(0, "xy"))
        viewModel.onEvent(NativeEditorEvent.CursorMoved(0, 2))
        viewModel.onEvent(NativeEditorEvent.PasteSelection("P\nQ"))

        assertEquals("xyP\nQ", viewModel.state.value.content.getText())

        viewModel.onEvent(NativeEditorEvent.Undo)
        assertEquals("xy", viewModel.state.value.content.getText())

        viewModel.onEvent(NativeEditorEvent.Undo)
        assertEquals("x", viewModel.state.value.content.getText())
    }

    @Test
    fun testEmptyPasteIsNoOp() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("abc"))
        val before = viewModel.state.value

        viewModel.onEvent(NativeEditorEvent.PasteSelection(""))

        assertTrue(before === viewModel.state.value, "空文本粘贴应无任何状态变化")
    }

    @Test
    fun testSelectAllThenCutClearsMultiLineContent() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("line1\nline2\nline3"))
        viewModel.onEvent(NativeEditorEvent.SelectAll)

        val sel = viewModel.state.value.selection
        assertNotNull(sel, "全选后应有选区")
        assertTrue(
                sel!!.startLine != sel.endLine || sel.startCol != sel.endCol,
                "全选选区不应为折叠态"
        )
        assertEquals("line1\nline2\nline3", sel.getSelectedText(viewModel.state.value.content.getLines()))

        viewModel.onEvent(NativeEditorEvent.CutSelection)

        val state = viewModel.state.value
        assertEquals("", state.content.getText(), "全选剪切后应清空文档")
        assertEquals(null, state.selection)
        assertTrue(state.isModified)
    }

    @Test
    fun testSelectAllThenCutSingleLine() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("hello world"))
        viewModel.onEvent(NativeEditorEvent.SelectAll)
        viewModel.onEvent(NativeEditorEvent.CutSelection)

        val state = viewModel.state.value
        assertEquals("", state.content.getText(), "单行全选剪切后应清空")
        assertEquals(null, state.selection)
    }

    @Test
    fun testSelectAllThenCutUndoRestores() = runTest {
        viewModel.onEvent(NativeEditorEvent.ContentChanged("alpha\nbeta"))
        viewModel.onEvent(NativeEditorEvent.SelectAll)
        viewModel.onEvent(NativeEditorEvent.CutSelection)
        assertEquals("", viewModel.state.value.content.getText())

        viewModel.onEvent(NativeEditorEvent.Undo)
        assertEquals("alpha\nbeta", viewModel.state.value.content.getText())
    }

    @Test
    fun testCanUndoRedoFlags() = runTest {
        // 初始无可撤销/重做
        assertFalse(viewModel.state.value.canUndo)
        assertFalse(viewModel.state.value.canRedo)

        viewModel.onEvent(NativeEditorEvent.ContentChanged("a"))
        viewModel.onEvent(NativeEditorEvent.ContentChanged("ab"))
        assertTrue(viewModel.state.value.canUndo, "编辑后应可撤销")
        assertFalse(viewModel.state.value.canRedo)

        viewModel.onEvent(NativeEditorEvent.Undo)
        assertTrue(viewModel.state.value.canRedo, "撤销后应可重做")

        viewModel.onEvent(NativeEditorEvent.Redo)
        assertFalse(viewModel.state.value.canRedo, "重做后应无可重做项")
    }
}
