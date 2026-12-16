package zhiqiu.app.fileharbor.ui.screen.smalinativeeditor.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.smali_apply_edit_actions
import fileharbor.shared.generated.resources.smali_edit_actions
import fileharbor.shared.generated.resources.smali_remove_line_directives
import fileharbor.shared.generated.resources.smali_remove_line_empty
import fileharbor.shared.generated.resources.smali_remove_line_summary
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogPrimaryButton
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.applewidgets.kmp.preference.SwitchPreference
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.codeeditor.NativeEditorViewModel

// Match complete directives only. Smali string literals and comments may mention ".line".
private val lineDirective = Regex(
    """^[\t ]*\.line[\t ]+[+-]?(?:0[xX][0-9a-fA-F]+|[0-9]+)[\t ]*(?:#[^\r\n]*)?(?:\r\n|\r|\n|\z)""",
    RegexOption.MULTILINE,
)

@Composable
internal fun SmaliEditActionsDialog(
    state: NativeEditorState,
    editor: NativeEditorViewModel,
    onDismiss: () -> Unit,
) {
    val count = remember(state.content, state.contentRevision) {
        lineDirective.findAll(state.content.getText()).count()
    }
    var removeLines by remember { mutableStateOf(false) }
    val canRemoveLines = count > 0 && !state.isReadOnly && !state.isLoading
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.smali_edit_actions)) },
        scrollContent = true,
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            DialogPrimaryButton(
                label = stringResource(Res.string.smali_apply_edit_actions),
                enabled = removeLines && canRemoveLines,
                onClick = {
                    removeLineDirectives(editor)
                    onDismiss()
                },
            )
        },
    ) {
        SwitchPreference(
            onCheckedChange = { removeLines = it },
            checked = removeLines && canRemoveLines,
            title = stringResource(Res.string.smali_remove_line_directives),
            enabled = canRemoveLines,
            summary = if (count == 0) stringResource(Res.string.smali_remove_line_empty)
            else stringResource(Res.string.smali_remove_line_summary, count),
            insideMargin = PaddingValues(0.dp),
        )
    }
}

internal fun removeLineDirectives(editor: NativeEditorViewModel) {
    val state = editor.state.value
    if (state.isReadOnly || state.isLoading) return

    val text = state.content.getText()
    val cleaned = lineDirective.replace(text, "")
    if (cleaned == text) return

    val cursor = editor.cursor
    val removedBeforeCursor = text.lineSequence().take(cursor.line)
        .count { lineDirective.matches(it) }
    val targetLine = cursor.line - removedBeforeCursor
    val targetColumn = cursor.column
    editor.onEvent(NativeEditorEvent.SelectionCleared)
    editor.onEvent(NativeEditorEvent.ContentChanged(cleaned))
    val content = editor.state.value.content
    val line = targetLine.coerceIn(0, content.lineCount - 1)
    editor.onEvent(NativeEditorEvent.CursorMoved(line, targetColumn.coerceIn(0, content.getLine(line).length)))
}
