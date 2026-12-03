package zhiqiu.app.fileobservers.ui.screen.dexviewer.components

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.dex_delete
import fileobserverskm.shared.generated.resources.dex_delete_confirm_message
import fileobserverskm.shared.generated.resources.dex_delete_confirm_title
import fileobserverskm.shared.generated.resources.dex_delete_force
import fileobserverskm.shared.generated.resources.dex_delete_refs_found
import fileobserverskm.shared.generated.resources.dex_delete_refs_more
import fileobserverskm.shared.generated.resources.dex_delete_refs_none
import fileobserverskm.shared.generated.resources.dex_delete_refs_scanning
import fileobserverskm.shared.generated.resources.dex_delete_safe
import fileobserverskm.shared.generated.resources.dex_delete_safe_hint
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.switcher.PillSwitcher
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexClassReference

private const val MAX_VISIBLE_REFS = 50

@Composable
fun DexDeleteConfirmDialog(
    selectedCount: Int,
    safeDelete: Boolean,
    onSafeDeleteChanged: (Boolean) -> Unit,
    isScanning: Boolean,
    references: List<DexClassReference>,
    isDeleting: Boolean,
    onScanReferences: () -> Unit,
    onClearReferences: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    LaunchedEffect(safeDelete) {
        if (safeDelete) {
            onScanReferences()
        } else {
            onClearReferences()
        }
    }

    val hasRefs = references.isNotEmpty()
    val confirmLabel = when {
        safeDelete && hasRefs -> stringResource(Res.string.dex_delete_force)
        else -> stringResource(Res.string.dex_delete)
    }

    AppDialog(
        onDismiss = { if (!isDeleting) onDismiss() },
        title = { DialogTitle(stringResource(Res.string.dex_delete_confirm_title)) },
        buttons = {
            DialogTextButton(
                label = stringResource(Res.string.cancel),
                onClick = onDismiss,
                enabled = !isDeleting
            )
            Spacer(modifier = Modifier.width(8.dp))
            DialogTextButton(
                label = confirmLabel,
                onClick = onConfirm,
                isDestructive = true,
                enabled = !isDeleting && !isScanning
            )
        }
    ) {
        Text(
            text = stringResource(Res.string.dex_delete_confirm_message, selectedCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(Res.string.dex_delete_safe),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(Res.string.dex_delete_safe_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PillSwitcher(
                checked = safeDelete,
                onCheckedChange = onSafeDeleteChanged,
                enabled = !isDeleting
            )
        }

        if (safeDelete) {
            Spacer(modifier = Modifier.height(12.dp))
            when {
                isScanning -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(Res.string.dex_delete_refs_scanning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                references.isEmpty() -> {
                    Text(
                        text = stringResource(Res.string.dex_delete_refs_none),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                else -> {
                    Text(
                        text = stringResource(Res.string.dex_delete_refs_found, references.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val visible = references.take(MAX_VISIBLE_REFS)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        items(visible, key = { "${it.fromClassName}_${it.reason}" }) { ref ->
                            Text(
                                text = "• ${ref.fromClassName}  (${ref.reason})",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                        if (references.size > MAX_VISIBLE_REFS) {
                            item {
                                Text(
                                    text = stringResource(
                                        Res.string.dex_delete_refs_more,
                                        references.size - MAX_VISIBLE_REFS
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
