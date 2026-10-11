package zhiqiu.app.fileobservers.ui.screen.texteditor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import zhiqiu.app.fileobservers.data.EditorSessionStore
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.codeeditor.NativeEditorViewModel
import zhiqiu.codeeditor.text.SelectionRange

// 停笔这么久才落盘：位置与会话是「顺手记一下」，不该跟手
private const val SESSION_AUTOSAVE_DEBOUNCE_MS = 1_500L

// 超过这个行数就不抄全文：getText() 是主线程 O(n) 拼接，大文件只为记位置不值当
private const val DRAFT_MAX_LINES = 20_000

/** 会话里值得触发保存的字段；渐进高亮之类的无关刷新不该惊动存储。 */
private data class SessionKey(
    val cursorLine: Int,
    val cursorColumn: Int,
    val selection: SelectionRange?,
    val collapsedFolds: Set<Int>,
    val contentRevision: Int,
    val isModified: Boolean,
    val lineSeparator: String,
    val language: String,
    val fileName: String,
)

/**
 * 编辑器会话自动保存：光标/选区/折叠/内容变动后去抖写入，未保存草稿一并带上。
 *
 * 放在组合期自动写、而不是等屏幕 dispose，是因为进程被系统杀掉时 onDispose 根本不会跑，
 * 而「回来还在原来的位置」恰恰在被杀的场景里最有用。
 *
 * [enabled] 由屏幕自己控制：载入指令发出后置 true，避免装载完成前把空文档的会话覆盖上去。
 * [persistDraft] 关掉它只记浏览位置——生成的内容（smali / 反编译 Java / ARSC XML）另有真相来源，
 * 抄一份文本草稿既恢复不了也没人再读。
 */
@OptIn(FlowPreview::class)
@Composable
fun EditorSessionAutosave(
    viewModel: NativeEditorViewModel,
    documentId: String,
    enabled: Boolean,
    persistDraft: Boolean = true,
) {
    LaunchedEffect(viewModel, documentId, enabled) {
        if (!enabled) return@LaunchedEffect
        viewModel.state
            .filter { !it.isLoading && it.error == null && it.showLargeFileWarning == null }
            .map { it.sessionKey() }
            .distinctUntilChanged()
            .debounce(SESSION_AUTOSAVE_DEBOUNCE_MS)
            .collect {
                val state = viewModel.state.value
                // 落盘前再确认一次：装载中途采到的是空文档，写进去就覆盖了上次的真实位置
                if (state.isLoading || state.error != null || state.showLargeFileWarning != null) {
                    return@collect
                }
                EditorSessionStore.store(
                    documentId = documentId,
                    session = viewModel.currentSession(),
                    draft = if (persistDraft) state.draftOrNull() else null,
                )
            }
    }
}

private fun NativeEditorState.sessionKey(): SessionKey =
    SessionKey(
        cursorLine = cursorLine,
        cursorColumn = cursorColumn,
        selection = selection,
        collapsedFolds = collapsedFolds,
        contentRevision = contentRevision,
        isModified = isModified,
        lineSeparator = lineSeparator.name,
        language = language.name,
        fileName = fileName,
    )

/** 未保存草稿全文；只读、没改动、或长到会拖累主线程的文档一律不抄。 */
private fun NativeEditorState.draftOrNull(): String? {
    if (!isModified || isReadOnly) return null
    if (content.lineCount > DRAFT_MAX_LINES) return null
    return content.getText()
}
