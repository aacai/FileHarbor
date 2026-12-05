package zhiqiu.app.fileobservers.ui.screen.smalieditor.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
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
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.FilterChip
import zhiqiu.app.fileobservers.ui.m3.Icon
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

/**
 * 通用的"未保存修改"确认对话框。
 * @param modifiedItems 可选，展示被修改的文件名列表（如多 dex 修改）。为空则不展示列表。
 */
@Composable
fun UnsavedChangesDialog(
    onDismiss: () -> Unit,
    onSaveAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit,
    modifiedItems: List<String> = emptyList()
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
        BasicText(
            text = stringResource(Res.string.smali_unsaved_message),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        )
        modifiedItems.forEach { name ->
            BasicText(
                text = "• $name",
                modifier = Modifier.padding(top = 6.dp),
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            )
        }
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
            BasicText(
                text = stringResource(Res.string.editor_saved),
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            )
        }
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
            BasicText(
                text = label,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { action() }
                    .padding(vertical = 10.dp),
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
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
        SelectionContainer { BasicText(
            text = error,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) }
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
                BasicText(
                    text = "No fields or methods found",
                    style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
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
        label = { BasicText(
            text = label,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
            maxLines = 1
        ) }
    )
}

@Composable
private fun SmaliMemberRow(
    member: SmaliMember,
    onClick: () -> Unit
) {
    val isField = member.type == SmaliMemberType.FIELD
    val labelColor = if (isField) OinkTheme.colors.accent else OinkTheme.colors.accent
    val displayName = if (member.descriptor.isBlank()) member.name else "${member.name}${member.descriptor}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = if (isField) "F" else "M",
            style = OinkTheme.textStyles.micro.copy(color = labelColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        BasicText(
            text = displayName,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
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
            tint = OinkTheme.colors.text2
        )
        Spacer(modifier = Modifier.width(16.dp))
        BasicText(
            text = label,
            modifier = Modifier.weight(1f),
            style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = OinkTheme.colors.accent
            )
        }
    }
}
