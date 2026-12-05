package zhiqiu.app.fileobservers.ui.screen.dexviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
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
import zhiqiu.switcher.PillSwitcher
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
        BasicText(
            text = stringResource(Res.string.dex_delete_confirm_message, selectedCount),
            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                BasicText(
                    text = stringResource(Res.string.dex_delete_safe),
                    style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
                )
                BasicText(
                    text = stringResource(Res.string.dex_delete_safe_hint),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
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
                        BasicText(
                            text = stringResource(Res.string.dex_delete_refs_scanning),
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                        )
                    }
                }
                references.isEmpty() -> {
                    BasicText(
                        text = stringResource(Res.string.dex_delete_refs_none),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent)
                    )
                }
                else -> {
                    BasicText(
                        text = stringResource(Res.string.dex_delete_refs_found, references.size),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val visible = references.take(MAX_VISIBLE_REFS)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        items(visible, key = { "${it.fromClassName}_${it.reason}" }) { ref ->
                            BasicText(
                                text = "• ${ref.fromClassName}  (${ref.reason})",
                                modifier = Modifier.padding(vertical = 2.dp),
                                style = OinkTheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
                            )
                        }
                        if (references.size > MAX_VISIBLE_REFS) {
                            item {
                                BasicText(
                                    text = stringResource(
                                        Res.string.dex_delete_refs_more,
                                        references.size - MAX_VISIBLE_REFS
                                    ),
                                    modifier = Modifier.padding(top = 4.dp),
                                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
