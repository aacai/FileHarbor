package zhiqiu.app.fileobservers.ui.screen.smalieditor.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.dex_decompile_error
import fileobserverskm.shared.generated.resources.dex_decompiling
import fileobserverskm.shared.generated.resources.editor_saved
import fileobserverskm.shared.generated.resources.ok
import fileobserverskm.shared.generated.resources.smali_discard_exit
import fileobserverskm.shared.generated.resources.smali_save_exit
import fileobserverskm.shared.generated.resources.smali_unsaved_message
import fileobserverskm.shared.generated.resources.smali_unsaved_title
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
import zhiqiu.app.fileobservers.core.util.SmaliCodeHelper
import zhiqiu.app.fileobservers.core.util.SmaliMember
import zhiqiu.app.fileobservers.core.util.SmaliMemberType
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle

@Composable
fun UnsavedChangesDialog(
    onDismiss: () -> Unit,
    onSaveAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.smali_unsaved_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.smali_discard_exit), onClick = onDiscardAndExit, isDestructive = true)
            Spacer(modifier = Modifier.width(8.dp))
            DialogTextButton(label = stringResource(Res.string.smali_save_exit), onClick = onSaveAndExit)
        }
    ) {
        Text(stringResource(Res.string.smali_unsaved_message))
    }
}

@Composable
fun SavingDialog() {
    AppDialog(
        onDismiss = {},
        title = { DialogTitle(stringResource(Res.string.editor_saved)) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.width(16.dp))
            Text(stringResource(Res.string.editor_saved))
        }
    }
}

@Composable
fun JavaDecompileMenuDialog(
    annotateResources: Boolean,
    hasApkResources: Boolean,
    onDismiss: () -> Unit,
    onToggleAnnotate: () -> Unit,
    onResourceLookup: () -> Unit,
    onSearch: () -> Unit,
    onJumpToLine: () -> Unit,
    onToggleWordWrap: () -> Unit,
    isWordWrap: Boolean
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle("Java") },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
        }
    ) {
        if (hasApkResources) {
            Text(
                text = if (annotateResources) "关闭资源 ID 注释" else "开启资源 ID 注释",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onToggleAnnotate()
                        onDismiss()
                    }
                    .padding(vertical = 10.dp)
            )
            Text(
                text = "资源 ID 查询",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onResourceLookup()
                        onDismiss()
                    }
                    .padding(vertical = 10.dp)
            )
        }
        Text(
            text = "搜索",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onSearch()
                    onDismiss()
                }
                .padding(vertical = 10.dp)
        )
        Text(
            text = "跳转行",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onJumpToLine()
                    onDismiss()
                }
                .padding(vertical = 10.dp)
        )
        Text(
            text = if (isWordWrap) "关闭自动换行" else "开启自动换行",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onToggleWordWrap()
                    onDismiss()
                }
                .padding(vertical = 10.dp)
        )
    }
}

@Composable
fun SmaliCodeMenuDialog(
    onDismiss: () -> Unit,
    onDecompileClick: () -> Unit,
    onDecompileLongClick: () -> Unit,
    onIrAnalysisClick: () -> Unit,
    onCopySelection: () -> Unit,
    onJumpToLine: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle("Code") },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
        }
    ) {
        listOf(
            "Java" to onDecompileClick,
            "Decompile Options" to onDecompileLongClick,
            "IR Analysis" to onIrAnalysisClick,
            "Copy Selection" to onCopySelection,
            "Go to Line" to onJumpToLine
        ).forEach { (label, action) ->
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { action() }
                    .padding(vertical = 10.dp)
            )
        }
    }
}

@Composable
fun DecompileErrorDialog(
    error: String,
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.dex_decompile_error)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.ok), onClick = onDismiss)
        }
    ) {
        SelectionContainer { Text(error) }
    }
}

@Composable
fun DecompilingDialog() {
    AppDialog(
        onDismiss = {},
        title = { DialogTitle(stringResource(Res.string.dex_decompiling)) }
    ) {
        CircularProgressIndicator()
    }
}

@Composable
fun DecompileModeDialog(
    className: String,
    currentType: String,
    currentJadxMode: String,
    settingsRepository: SettingsRepository,
    onDismiss: () -> Unit,
    onSelect: (DecompilerUtils.DecompilerType, DecompilerUtils.JadxMode) -> Unit
) {
    val scope = rememberCoroutineScope()
    val simpleName = className.substringAfterLast('.')

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(simpleName) }
    ) {
        Column {
            DecompileOption(
                label = "JADX Auto",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_AUTO,
                onClick = {
                    scope.launch { settingsRepository.setDecompileType(SettingsRepository.VALUE_DECOMPILE_JADX); settingsRepository.setDecompileJadxMode(SettingsRepository.VALUE_JADX_MODE_AUTO) }
                    onSelect(DecompilerUtils.DecompilerType.JADX, DecompilerUtils.JadxMode.AUTO)
                }
            )
            DecompileOption(
                label = "JADX Restructure",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE,
                onClick = {
                    scope.launch { settingsRepository.setDecompileType(SettingsRepository.VALUE_DECOMPILE_JADX); settingsRepository.setDecompileJadxMode(SettingsRepository.VALUE_JADX_MODE_RESTRUCTURE) }
                    onSelect(DecompilerUtils.DecompilerType.JADX, DecompilerUtils.JadxMode.RESTRUCTURE)
                }
            )
            DecompileOption(
                label = "JADX Simple",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_SIMPLE,
                onClick = {
                    scope.launch { settingsRepository.setDecompileType(SettingsRepository.VALUE_DECOMPILE_JADX); settingsRepository.setDecompileJadxMode(SettingsRepository.VALUE_JADX_MODE_SIMPLE) }
                    onSelect(DecompilerUtils.DecompilerType.JADX, DecompilerUtils.JadxMode.SIMPLE)
                }
            )
            DecompileOption(
                label = "JADX Fallback",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_JADX && currentJadxMode == SettingsRepository.VALUE_JADX_MODE_FALLBACK,
                onClick = {
                    scope.launch { settingsRepository.setDecompileType(SettingsRepository.VALUE_DECOMPILE_JADX); settingsRepository.setDecompileJadxMode(SettingsRepository.VALUE_JADX_MODE_FALLBACK) }
                    onSelect(DecompilerUtils.DecompilerType.JADX, DecompilerUtils.JadxMode.FALLBACK)
                }
            )
        }
    }
}

@Composable
fun SmaliMembersDialog(
    members: List<SmaliMember>,
    onDismiss: () -> Unit,
    onMemberClick: (Int) -> Unit
) {
    var filter by remember { mutableStateOf(SmaliMemberFilter.ALL) }
    val fields = SmaliCodeHelper.fields(members)
    val methods = SmaliCodeHelper.methods(members)
    val visibleMembers = when (filter) {
        SmaliMemberFilter.ALL -> members
        SmaliMemberFilter.FIELDS -> fields
        SmaliMemberFilter.METHODS -> methods
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle("Members") },
        buttons = {
            DialogTextButton(label = "Cancel", onClick = onDismiss)
        },
        content = {
            if (members.isEmpty()) {
                Text(
                    text = "No fields or methods found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        SmaliMemberFilterChip(
                            label = "All (${members.size})",
                            selected = filter == SmaliMemberFilter.ALL,
                            onClick = { filter = SmaliMemberFilter.ALL }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SmaliMemberFilterChip(
                            label = "Fields (${fields.size})",
                            selected = filter == SmaliMemberFilter.FIELDS,
                            onClick = { filter = SmaliMemberFilter.FIELDS }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SmaliMemberFilterChip(
                            label = "Methods (${methods.size})",
                            selected = filter == SmaliMemberFilter.METHODS,
                            onClick = { filter = SmaliMemberFilter.METHODS }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(400.dp)) {
                        items(visibleMembers, key = { "${it.type}-${it.line}-${it.name}-${it.descriptor}" }) { member ->
                            SmaliMemberRow(
                                member = member,
                                onClick = {
                                    onMemberClick(member.line)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    )
}

private enum class SmaliMemberFilter {
    ALL,
    FIELDS,
    METHODS
}

@Composable
private fun SmaliMemberFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) }
    )
}

@Composable
private fun SmaliMemberRow(
    member: SmaliMember,
    onClick: () -> Unit
) {
    val isField = member.type == SmaliMemberType.FIELD
    val labelColor = if (isField) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    val displayName = if (member.descriptor.isBlank()) member.name else "${member.name}${member.descriptor}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (isField) "F" else "M",
            style = MaterialTheme.typography.labelSmall,
            color = labelColor
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = displayName,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DecompileOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Code,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}