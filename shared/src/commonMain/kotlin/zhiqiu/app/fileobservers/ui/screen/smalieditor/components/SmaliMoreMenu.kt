package zhiqiu.app.fileobservers.ui.screen.smalieditor.components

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorState
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmaliMoreMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    state: TextEditorState,
    viewModel: TextEditorViewModel
) {
    if (!expanded) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            MenuSectionLabel("Edit")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuActionChip(
                    icon = Icons.Default.ContentCopy,
                    label = "Copy Selection",
                    onClick = { viewModel.copySelection(); onDismiss() }
                )
                MenuActionChip(
                    icon = Icons.Default.SyncAlt,
                    label = stringResource(Res.string.editor_go_to_line),
                    onClick = { viewModel.jumpToLine(); onDismiss() }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            MenuSectionLabel(stringResource(Res.string.editor_toggle_comment).substringBefore(" "))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuActionChip(
                    icon = Icons.Default.ContentCopy,
                    label = stringResource(Res.string.editor_toggle_comment),
                    onClick = { viewModel.toggleComment(); onDismiss() }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            MenuSectionLabel("View")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuActionChip(
                    icon = if (state.isReadOnly) Icons.Default.Lock else Icons.Default.LockOpen,
                    label = stringResource(if (state.isReadOnly) Res.string.editor_read_only_on else Res.string.editor_read_only_off),
                    onClick = { viewModel.toggleReadOnly(); onDismiss() }
                )
                MenuActionChip(
                    icon = Icons.AutoMirrored.Filled.WrapText,
                    label = stringResource(if (state.isWordWrap) Res.string.editor_word_wrap_on else Res.string.editor_word_wrap_off),
                    onClick = { viewModel.toggleWordWrap(); onDismiss() }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            MenuSectionLabel(stringResource(Res.string.editor_font_size, state.fontSize).substringBefore(" "))
            FontSizeSelector(
                currentSize = state.fontSize,
                onDecrease = { viewModel.setFontSize(state.fontSize - 1) },
                onIncrease = { viewModel.setFontSize(state.fontSize + 1) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            MenuSectionLabel(stringResource(Res.string.editor_tab_size, state.tabSize).substringBefore(" "))
            TabSizeSelector(
                currentTabSize = state.tabSize,
                onTabSizeSelected = { viewModel.setTabSize(it) }
            )
        }
    }
}

@Composable
private fun MenuSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun MenuActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FontSizeSelector(
    currentSize: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onDecrease,
            enabled = currentSize > 8,
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = "Decrease",
                modifier = Modifier.padding(8.dp),
                tint = if (currentSize > 8) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.small
        ) {
            Text(
                text = "${currentSize}sp",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Surface(
            onClick = onIncrease,
            enabled = currentSize < 32,
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Icon(
                Icons.Default.KeyboardArrowUp,
                contentDescription = "Increase",
                modifier = Modifier.padding(8.dp),
                tint = if (currentSize < 32) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            )
        }
    }
}

@Composable
private fun TabSizeSelector(
    currentTabSize: Int,
    onTabSizeSelected: (Int) -> Unit
) {
    Row(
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    fontSize = 14.sp,
                    color = if (currentTabSize == size) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}