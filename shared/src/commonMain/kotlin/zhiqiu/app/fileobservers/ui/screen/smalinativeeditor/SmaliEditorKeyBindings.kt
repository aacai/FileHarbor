package zhiqiu.app.fileobservers.ui.screen.smalinativeeditor

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeCodeEditor
/**
 * Smali 编辑器快捷键解析出的语义动作。
 * 与 Compose 焦点/KeyEvent 构造解耦，便于在单元测试中直接以基础类型断言。
 */
enum class SmaliEditorKeyAction {
    None,
    Save,
    Undo,
    Redo,
    SelectAll,
    OpenSearch,
    GotoLine,
    ToggleWordWrap,
    RequestBack,
}

/**
 * 将一次键盘事件解析为 [SmaliEditorKeyAction]。
 *
 * 规则：
 * - 仅 KeyDown 阶段响应；
 * - Ctrl / Cmd( Meta ) 组合键映射为编辑动作；
 * - Esc 单独触发返回（交由退出确认逻辑决定是否弹未保存对话框）；
 * - 其余情况（含纯字符、Ctrl+C/V/X 等由编辑器内部处理的剪贴板键）返回 [SmaliEditorKeyAction.None]。
 *
 * 剪贴板类快捷键（复制/剪切/粘贴）交由 [NativeCodeEditor] 自身处理，这里不拦截，
 * 避免与编辑器内部逻辑重复触发。
 */
internal fun resolveSmaliEditorKeyAction(
    key: Key,
    ctrlOrMetaDown: Boolean,
    shiftDown: Boolean,
    type: KeyEventType,
): SmaliEditorKeyAction {
    if (type != KeyEventType.KeyDown) return SmaliEditorKeyAction.None
    if (!ctrlOrMetaDown) {
        return if (key == Key.Escape) SmaliEditorKeyAction.RequestBack else SmaliEditorKeyAction.None
    }
    return when (key) {
        Key.Z -> if (shiftDown) SmaliEditorKeyAction.Redo else SmaliEditorKeyAction.Undo
        Key.Y -> SmaliEditorKeyAction.Redo
        Key.A -> SmaliEditorKeyAction.SelectAll
        Key.F -> SmaliEditorKeyAction.OpenSearch
        Key.G -> SmaliEditorKeyAction.GotoLine
        Key.W -> SmaliEditorKeyAction.ToggleWordWrap
        Key.S -> SmaliEditorKeyAction.Save
        else -> SmaliEditorKeyAction.None
    }
}
