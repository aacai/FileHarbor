package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_font_size
import fileobserverskm.shared.generated.resources.editor_go_to_line
import fileobserverskm.shared.generated.resources.editor_read_only_off
import fileobserverskm.shared.generated.resources.editor_read_only_on
import fileobserverskm.shared.generated.resources.editor_tab_size
import fileobserverskm.shared.generated.resources.editor_toggle_comment
import fileobserverskm.shared.generated.resources.editor_word_wrap_off
import fileobserverskm.shared.generated.resources.editor_word_wrap_on
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

@Composable
fun EditorMoreMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    state: TextEditorState,
    viewModel: TextEditorViewModel
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.editor_go_to_line)) },
            onClick = { viewModel.jumpToLine(); onDismiss() },
            leadingIcon = { Icon(Icons.Default.SyncAlt, null) }
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.editor_toggle_comment)) },
            onClick = { viewModel.toggleComment(); onDismiss() },
            leadingIcon = { Icon(Icons.Default.ContentCopy, null) }
        )
        HorizontalDivider()
        if (!state.isReadOnly) {
            DropdownMenuItem(
                text = { Text(stringResource(if (state.isReadOnly) Res.string.editor_read_only_on else Res.string.editor_read_only_off)) },
                onClick = { viewModel.toggleReadOnly(); onDismiss() },
                leadingIcon = {
                    Icon(
                        if (state.isReadOnly) Icons.Default.Lock else Icons.Default.LockOpen,
                        null
                    )
                }
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(if (state.isWordWrap) Res.string.editor_word_wrap_on else Res.string.editor_word_wrap_off)) },
            onClick = { viewModel.toggleWordWrap(); onDismiss() },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.WrapText, null) }
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.editor_font_size, state.fontSize)) },
            onClick = {},
            enabled = false,
            leadingIcon = { Icon(Icons.Default.FormatSize, null) }
        )
        FontSizeSelector(
            currentSize = state.fontSize,
            onDecrease = { viewModel.setFontSize(state.fontSize - 1) },
            onIncrease = { viewModel.setFontSize(state.fontSize + 1) }
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.editor_tab_size, state.tabSize)) },
            onClick = {},
            enabled = false
        )
        TabSizeSelector(
            currentTabSize = state.tabSize,
            onTabSizeSelected = { viewModel.setTabSize(it); onDismiss() }
        )
    }
}

@Composable
private fun FontSizeSelector(
    currentSize: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier.padding(start = 48.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onDecrease,
            enabled = currentSize > 8
        ) {
            Icon(Icons.Default.KeyboardArrowDown, null)
        }
        Text(
            "$currentSize",
            modifier = Modifier.width(32.dp),
            fontSize = 14.sp
        )
        IconButton(
            onClick = onIncrease,
            enabled = currentSize < 32
        ) {
            Icon(Icons.Default.KeyboardArrowUp, null)
        }
    }
}

@Composable
private fun TabSizeSelector(
    currentTabSize: Int,
    onTabSizeSelected: (Int) -> Unit
) {
    Row(
        modifier = Modifier.padding(start = 48.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(2, 4, 8).forEach { size ->
            Surface(
                onClick = { onTabSizeSelected(size) },
                color = if (currentTabSize == size) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    "$size",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    fontSize = 13.sp,
                    color = if (currentTabSize == size) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}