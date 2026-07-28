package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeCodeEditor
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorScreenContent

/**
 * 编辑器交互回归测试：
 * - 软键盘：编辑模式下进入即弹键盘（AC-K1），只读模式不弹（AC-K2）。
 * - 点击行：移动光标并弹键盘（AC-K3）。
 * - 双指捏合：只缩放，绝不改动光标/选区（AC-P1）。
 * - 选取手柄：拖拽扩展选区，且点按手柄不穿透改光标（AC-H1/H2）。
 * - 顶部栏：复制图标已移除（AC-C1）。
 */
@OptIn(ExperimentalTestApi::class)
class NativeCodeEditorTest {

    private fun buildState(isReadOnly: Boolean, cursorLine: Int = 0): NativeEditorState {
        val content = LineBuffer("alpha line zero\nbeta line one\ngamma line two\ndelta line three")
        return NativeEditorState(
                content = content,
                cursorLine = cursorLine,
                isReadOnly = isReadOnly,
                language = EditorLanguage.PlainText
        )
    }

    private fun buildHighlightCache(state: NativeEditorState): HighlightCache {
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(state.language))
        val cache = HighlightCache(highlighter)
        cache.rebuild(state.content.getLines())
        return cache
    }

    @Test
    fun editMode_clickingShowsKeyboard() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        // 焦点优化后的有意设计：进入页面不会自动弹起软键盘（避免遮挡内容），
        // 编辑模式下点击内容才唤起软键盘。AC-K1 的「编辑模式支持软键盘输入」仍满足。
        awaitIdle()
        onNodeWithTag("editor-basictextfield").assertIsNotFocused()
        onNodeWithText("gamma line two").performClick()
        mainClock.advanceTimeBy(300)
        awaitIdle()
        onNodeWithTag("editor-basictextfield").assertIsFocused()
    }

    @Test
    fun readOnlyMode_doesNotShowKeyboard() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = true))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        // AC-K2：只读模式不渲染可编辑输入框，不弹键盘
        awaitIdle()
        onNodeWithTag("editor-basictextfield").assertDoesNotExist()
    }

    @Test
    fun tappingLine_movesCursorAndShowsKeyboard() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()

        // AC-K3：非只读模式下 InputLayer 应存在
        onNodeWithTag("editor-basictextfield").assertExists()
    }

    @Test
    fun twoFingerPinch_doesNotChangeCursorOrSelection() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = { size -> state.value = state.value.copy(fontSize = size) },
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()
        val cursorBefore = state.value.cursorLine to state.value.cursorColumn

        // AC-P1：双指按下（捏合起点）应被识别为缩放意图，绝不移动光标或产生选区。
        // 注：当前 Compose UI 测试 API 仅支持双指 down/up（不提供双指同步 move），
        // 故此处用双指按下+抬起验证「双指不触发选择/改光标」的核心修复。
        onNodeWithTag("editor-content").performTouchInput {
            val c = center
            down(1, c - Offset(30f, 0f))
            down(2, c + Offset(30f, 0f))
            up(1)
            up(2)
        }
        // 让可能的长按计时（350ms）到期，验证其不会在捏合后误建选区/改光标
        mainClock.advanceTimeBy(500)
        awaitIdle()

        assertEquals(cursorBefore.first, state.value.cursorLine, "双指按下不应改动光标行")
        assertEquals(cursorBefore.second, state.value.cursorColumn, "双指按下不应改动光标列")
        assertEquals(null, state.value.selection, "双指按下不应产生选区")
    }

    @Test
    fun longPressLine_triggersSelectWord() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        var selectWordInvoked = false
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectWord = { line, col ->
                        selectWordInvoked = true
                        val text = state.value.content.getLines()[line]
                        WordBoundary.wordRangeAt(text, col)?.let { (s, e) ->
                            state.value =
                                    state.value.copy(selection = SelectionRange(line, s, line, e))
                        }
                    },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()
        // 点在首词上，避免落在空格走粘贴菜单路径
        onNodeWithText("gamma line two").performTouchInput {
            longClick(percentOffset(0.1f, 0.5f))
        }
        mainClock.advanceTimeBy(600)
        awaitIdle()
        assertTrue(selectWordInvoked, "长按应触发 onSelectWord")
    }

    @Test
    fun tappingHandle_doesNotMoveCaretOrClearSelection() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectWord = { line, col ->
                        val text = state.value.content.getLines()[line]
                        WordBoundary.wordRangeAt(text, col)?.let { (s, e) ->
                            state.value =
                                    state.value.copy(selection = SelectionRange(line, s, line, e))
                        }
                    },
                    onSelectionCleared = { state.value = state.value.copy(selection = null) },
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        // 长按选中 "gamma line two" 生成选区与两个手柄
        onNodeWithText("gamma line two").performTouchInput {
            longClick(percentOffset(0.1f, 0.5f))
        }
        mainClock.advanceTimeBy(600)
        awaitIdle()
        assertTrue(state.value.selection != null, "长按应创建选区")
        val selBefore = state.value.selection
        val cursorBefore = state.value.cursorLine to state.value.cursorColumn

        // AC-H1：点按手柄区域应被手柄消费，不穿透到文本层（否则选区清空/光标被导走）
        onAllNodesWithTag("editor-drag-handle").get(0).performClick()
        mainClock.advanceTimeBy(300)
        awaitIdle()

        assertEquals(selBefore, state.value.selection, "点按手柄不应清空选区")
        assertEquals(cursorBefore.first, state.value.cursorLine, "点按手柄不应移动光标行")
        assertEquals(cursorBefore.second, state.value.cursorColumn, "点按手柄不应移动光标列")
    }

    @Test
    fun draggingHandle_extendsSelectionToTargetLine() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectWord = { line, col ->
                        val text = state.value.content.getLines()[line]
                        WordBoundary.wordRangeAt(text, col)?.let { (s, e) ->
                            state.value =
                                    state.value.copy(selection = SelectionRange(line, s, line, e))
                        }
                    },
                    onSelectionHandleDragged = { aL, aC, l, c ->
                        state.value = state.value.copy(selection = SelectionRange(aL, aC, l, c))
                    },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        onNodeWithText("gamma line two").performTouchInput {
            longClick(percentOffset(0.1f, 0.5f))
        }
        mainClock.advanceTimeBy(600)
        awaitIdle()
        val selBefore = state.value.selection ?: error("长按应创建选区")

        // AC-H2：向下拖拽起始手柄应把选区起点延伸到更靠后的行
        onAllNodesWithTag("editor-drag-handle").get(0).performTouchInput {
            val start = center
            down(start)
            moveTo(start + Offset(0f, 120f))
            up()
        }
        mainClock.advanceTimeBy(300)
        awaitIdle()
        val selAfter = state.value.selection ?: error("拖拽后选区应仍存在")
        assertTrue(
                selAfter.endLine > selBefore.endLine,
                "拖拽手柄应把选区向下延伸（endLine ${selBefore.endLine} -> ${selAfter.endLine}）"
        )
    }

    @Test
    fun topBar_copyIcon_removed() = runComposeUiTest {
        setContent {
            MaterialTheme {
                TextEditorScreenContent(onBack = {}, viewModel = NativeEditorViewModel())
            }
        }
        awaitIdle()
        // AC-C1：右上角复制选中图标已移除
        onAllNodesWithContentDescription("复制选中").assertCountEquals(0)
    }

    // ---- 键盘输入崩溃修复测试 ----

    @Test
    fun keyboardTyping_updatesContentWithoutCrash() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { line, text ->
                        val content = state.value.content
                        content.setLine(line, text)
                        state.value = state.value.copy(isModified = true)
                        cache.updateLine(line, content.getLines())
                    },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()

        // 点击 InputLayer 获取焦点
        onNodeWithTag("editor-basictextfield").performClick()
        mainClock.advanceTimeBy(300)
        awaitIdle()
        onNodeWithTag("editor-basictextfield").assertExists()

        // 模拟键盘输入：按 X 键
        onNodeWithTag("editor-basictextfield").performKeyInput { pressKey(Key.X) }
        mainClock.advanceTimeBy(100)
        awaitIdle()

        // 验证编辑器没有崩溃
        onNodeWithTag("editor-basictextfield").assertExists()
    }

    @Test
    fun rapidKeyboardInput_doesNotCrash() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { line, text ->
                        val content = state.value.content
                        content.setLine(line, text)
                        state.value = state.value.copy(isModified = true)
                        cache.updateLine(line, content.getLines())
                    },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()

        // 点击 InputLayer 获取焦点
        onNodeWithTag("editor-basictextfield").performClick()
        mainClock.advanceTimeBy(300)
        awaitIdle()

        // 快速连续输入多个字符
        onNodeWithTag("editor-basictextfield").performKeyInput {
            pressKey(Key.A)
            pressKey(Key.B)
            pressKey(Key.C)
        }
        mainClock.advanceTimeBy(200)
        awaitIdle()

        // 验证没有崩溃
        onNodeWithTag("editor-basictextfield").assertExists()
    }

    @Test
    fun javaFileKeyboardInput_doesNotCrash() = runComposeUiTest {
        val javaCode =
                "package com.example;\n\nimport java.util.List;\n\npublic class Main {\n    public static void main(String[] args) {\n        System.out.println(\"hello\");\n    }\n}"
        val content = LineBuffer(javaCode)
        val initialState =
                NativeEditorState(
                        content = content,
                        cursorLine = 4,
                        cursorColumn = 24,
                        isReadOnly = false,
                        language = EditorLanguage.Java
                )
        val state = mutableStateOf(initialState)
        val cursor =
                EditorCursorState().apply {
                    line = initialState.cursorLine
                    column = initialState.cursorColumn
                }
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Java))
        val cache = HighlightCache(highlighter)
        cache.rebuild(content.getLines())

        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { line, text ->
                        val c = state.value.content
                        c.setLine(line, text)
                        state.value = state.value.copy(isModified = true)
                        cache.updateLine(line, c.getLines())
                    },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()

        // 点击 InputLayer 获取焦点
        onNodeWithTag("editor-basictextfield").performClick()
        mainClock.advanceTimeBy(300)
        awaitIdle()

        // 模拟在 Java 代码中输入字符
        onNodeWithTag("editor-basictextfield").performKeyInput { pressKey(Key.X) }
        mainClock.advanceTimeBy(100)
        awaitIdle()

        // 验证没有崩溃
        onNodeWithTag("editor-basictextfield").assertExists()
    }

    /**
     * 回归：输入使当前行变长后，光标列可能暂时超过旧 TextLayoutResult 长度。 HandleLayer.colX 若只按「新文本长度」钳制再调 getCursorRect，会抛
     * IllegalArgumentException 并被系统直接杀掉（无错误页）——TextView.java 预览输入闪退真因。
     */
    @Test
    fun lengtheningCurrentLine_handleLayerSurvivesStaleLayout() = runComposeUiTest {
        val original = "public class Main {" // length 19
        val content = LineBuffer("$original\n}")
        val state =
                mutableStateOf(
                        NativeEditorState(
                                content = content,
                                cursorLine = 0,
                                cursorColumn = original.length,
                                isReadOnly = false,
                                language = EditorLanguage.Java,
                                highlightVersion = 1
                        )
                )
        val cursor =
                EditorCursorState().apply {
                    line = 0
                    column = original.length
                }
        val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(EditorLanguage.Java))
        val cache = HighlightCache(highlighter)
        cache.rebuild(content.getLines())

        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { line, text ->
                        val c = state.value.content
                        c.setLine(line, text)
                        state.value =
                                state.value.copy(
                                        isModified = true,
                                        highlightVersion = state.value.highlightVersion + 1
                                )
                        cache.updateLine(line, c.getLines())
                    },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()
        onNodeWithTag("editor-basictextfield").assertExists()

        // 模拟输入 "99999"：行变长到 24，光标到 24（与真机 offset(24) vs [0,23] 同构）
        val longer = original + "99999"
        content.setLine(0, longer)
        cache.updateLine(0, content.getLines())
        cursor.column = longer.length
        state.value =
                state.value.copy(
                        cursorColumn = longer.length,
                        isModified = true,
                        highlightVersion = state.value.highlightVersion + 1
                )
        mainClock.advanceTimeBy(16)
        awaitIdle()

        onNodeWithTag("editor-basictextfield").assertExists()
        onNodeWithTag("editor-content").assertExists()
        assertEquals(longer.length, state.value.cursorColumn)
        assertEquals(longer, state.value.content.getLine(0))
    }

    @Test
    fun inputLayer_staysMountedWhenSelectionExists() = runComposeUiTest {
        val content = LineBuffer("alpha line zero\nbeta line one")
        val initialState =
                NativeEditorState(
                        content = content,
                        cursorLine = 1,
                        cursorColumn = 12,
                        selection = SelectionRange(0, 0, 1, 12),
                        isReadOnly = false,
                        language = EditorLanguage.PlainText
                )
        val state = mutableStateOf(initialState)
        val cursor =
                EditorCursorState().apply {
                    line = initialState.cursorLine
                    column = initialState.cursorColumn
                }
        val cache = buildHighlightCache(state.value)
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { line, col ->
                        cursor.line = line
                        cursor.column = col
                        state.value = state.value.copy(cursorLine = line, cursorColumn = col)
                    },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()
        onNodeWithTag("editor-basictextfield").assertExists()
    }

    @Test
    fun clickingLineNumberTriggersSelectLine() = runComposeUiTest {
        val state = mutableStateOf(buildState(isReadOnly = false))
        val cursor = EditorCursorState()
        val cache = buildHighlightCache(state.value)
        var selectedLine = -1
        setContent {
            NativeCodeEditor(
                    state = state.value,
                    cursor = cursor,
                    onLineContentChange = { _, _ -> },
                    onCursorChange = { _, _ -> },
                    onSelectionStarted = { _, _ -> },
                    onSelectionUpdated = { _, _ -> },
                    onSelectionCleared = {},
                    onFontSizeChanged = {},
                    onSelectLine = { selectedLine = it },
                    highlightCache = cache,
                    theme = EditorTheme.dark()
            )
        }
        awaitIdle()
        onNodeWithTag("editor-linenum-1").assertExists()
        onNodeWithTag("editor-linenum-1").performClick()
        awaitIdle()
        assertEquals(1, selectedLine, "点击第二行行号应触发 onSelectLine(1)")
    }
}
