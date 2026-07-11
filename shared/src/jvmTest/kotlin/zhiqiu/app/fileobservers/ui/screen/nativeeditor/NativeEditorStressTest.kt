package zhiqiu.app.fileobservers.ui.screen.nativeeditor

import androidx.compose.ui.text.AnnotatedString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * 编辑器健壮性自测（忠实复现用户场景）：
 * 加载 Java 内容 -> 进入编辑 -> 连续模拟键盘输入（行级 + 全文替换混合）-> 反复切换语法，
 * 每次输入后都像 ReadOnlyLine 那样对每一行调用 getAnnotatedLine 渲染。
 *
 * 断言：全程不抛异常、state.error 始终为 null、渲染文本与源文本逐字一致。
 * 这覆盖了「预览 Java 输入崩溃」与「切换语法崩溃」两条用户反馈路径（当前为单线程修复）。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NativeEditorStressTest {

    private val theme = EditorTheme.dark()

    // 一份接近真实的 Java 片段：含块注释、行注释、字符串、注解、关键字、数字
    private val javaSample = buildString {
        appendLine("package com.example.demo;")
        appendLine("")
        appendLine("import java.util.List;")
        appendLine("import java.util.Map;")
        appendLine("")
        appendLine("/** 示例类 */")
        appendLine("public class Demo<T> {")
        appendLine("    private static final int MAX = 1024;")
        appendLine("    private String name = \"hello\\nworld\";")
        appendLine("    @Override")
        appendLine("    public void run() {")
        appendLine("        // 计算总和")
        appendLine("        int sum = 0;")
        appendLine("        for (int i = 0; i < MAX; i++) {")
        appendLine("            sum += i * 2;")
        appendLine("        }")
        appendLine("        System.out.println(\"sum=\" + sum);")
        appendLine("    }")
        appendLine("}")
    }

    @BeforeTest
    fun setUp() {
        // 让 viewModelScope（Dispatchers.Main）在测试中可用；UnconfinedTestDispatcher 让后台高亮任务在
        // advanceUntilIdle 时推进到完成，忠实模拟主线程串行执行。
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun renderAll(vm: NativeEditorViewModel) {
        val lines = vm.state.value.content.getLines()
        val selection = vm.state.value.selection
        for (i in lines.indices) {
            val base: AnnotatedString = vm.highlightCache.getAnnotatedLine(i, lines[i], theme)
            assertTrue(base.text == lines[i], "渲染文本应与源文本逐字一致，line=$i")
            // 复现 ReadOnlyLine 的选区叠加，验证 addStyle 在任意选区下都不抛异常
            if (selection != null) {
                val range = selection.getSelectedRangeInLine(i)
                if (range != null) {
                    val start = range.first.coerceIn(0, lines[i].length)
                    val end = if (range.last >= lines[i].length) lines[i].length else range.last + 1
                    if (end > start) {
                        val styled =
                            androidx.compose.ui.text.buildAnnotatedString {
                                append(base)
                                addStyle(
                                    androidx.compose.ui.text.SpanStyle(
                                        background = theme.selectionBackground
                                    ),
                                    start,
                                    end
                                )
                            }
                        assertTrue(styled.text == lines[i], "选区渲染文本应一致，line=$i")
                    }
                }
            }
        }
    }

    @Test
    fun singleThread_typingAndSwitchingDoesNotCrash() =
        runTest {
            val vm = NativeEditorViewModel()
            // 模拟「打开 Java 文件预览」：先灌入内容，再切到 Java（prefill + 渐进上色）
            vm.onEvent(NativeEditorEvent.ContentChanged(javaSample))
            vm.onEvent(NativeEditorEvent.LanguageChanged(EditorLanguage.Java))
            advanceUntilIdle()

            renderAll(vm)
            assertNull(vm.state.value.error, "加载 Java 后不应出现错误: ${vm.state.value.error}")

            val rnd = Random(42)
            val languages =
                listOf(
                    EditorLanguage.Java,
                    EditorLanguage.Kotlin,
                    EditorLanguage.PlainText,
                    EditorLanguage.C,
                    EditorLanguage.CPlus
                )

            repeat(400) { step ->
                val lines = vm.state.value.content.getLines()
                val lineIndex = rnd.nextInt(lines.size)
                val cur = lines[lineIndex]
                // 三种输入形态：行级插入字符 / 全文替换（粘贴、大改）/ 回车换行（结构性行变更）
                val mode = rnd.nextInt(3)
                if (mode == 0) {
                    val insertAt = rnd.nextInt(cur.length + 1)
                    val ch =
                        when (rnd.nextInt(8)) {
                            0 -> '/'
                            1 -> '*'
                            2 -> '"'
                            3 -> '\''
                            4 -> '@'
                            5 -> '{'
                            else -> ('a' + rnd.nextInt(26))
                        }
                    val newLine = cur.substring(0, insertAt) + ch + cur.substring(insertAt)
                    vm.onEvent(NativeEditorEvent.LineContentChanged(lineIndex, newLine))
                } else if (mode == 1) {
                    val replaced = javaSample.replace("sum", "sum_$step")
                    vm.onEvent(NativeEditorEvent.ContentChanged(replaced))
                } else {
                    // 回车：在随机列把当前行一分为二（handleEnterKey 内部做 setLine+insertLine+rebuild）
                    val col = rnd.nextInt(cur.length + 1)
                    vm.onEvent(NativeEditorEvent.EnterPressed(lineIndex, col))
                }

                if (step % 7 == 0) {
                    vm.onEvent(NativeEditorEvent.LanguageChanged(languages[step % languages.size]))
                    advanceUntilIdle()
                }

                // 偶尔构造跨行选区，复现选区渲染路径
                if (step % 11 == 5) {
                    val last = (lines.size - 1).coerceAtLeast(0)
                    vm.onEvent(NativeEditorEvent.SelectionStarted(0, 0))
                    vm.onEvent(NativeEditorEvent.SelectionUpdated(last, lines[last].length))
                }

                try {
                    renderAll(vm)
                } catch (t: Throwable) {
                    fail("第 $step 步渲染崩溃: ${t::class.simpleName}: ${t.message}\n${t.stackTraceToString()}")
                }
                assertNull(
                    vm.state.value.error,
                    "第 $step 步产生未预期错误: ${vm.state.value.error}"
                )
            }
        }
}
