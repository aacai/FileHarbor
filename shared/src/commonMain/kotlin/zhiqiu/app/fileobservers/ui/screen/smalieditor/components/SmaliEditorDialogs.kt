package zhiqiu.app.fileobservers.ui.screen.smalieditor.components

import fileobserverskm.shared.generated.resources.Res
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.core.util.DecompilerUtils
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
            DecompileOption(
                label = "Vineflower",
                selected = currentType == SettingsRepository.VALUE_DECOMPILE_VINEFLOWER,
                onClick = {
                    scope.launch { settingsRepository.setDecompileType(SettingsRepository.VALUE_DECOMPILE_VINEFLOWER) }
                    onSelect(DecompilerUtils.DecompilerType.VINEFLOWER, DecompilerUtils.JadxMode.AUTO)
                }
            )
        }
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