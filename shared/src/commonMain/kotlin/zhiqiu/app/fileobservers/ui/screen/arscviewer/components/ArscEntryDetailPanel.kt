package zhiqiu.app.fileobservers.ui.screen.arscviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import zhiqiu.app.fileobservers.ui.m3.AlertDialog
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.FilledTonalButton
import zhiqiu.app.fileobservers.ui.m3.FilledTonalIconButton
import zhiqiu.app.fileobservers.ui.m3.FilterChip
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.LinearProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.basic.Surface
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.arsc_edit_xml
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscDetailSubTab
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscEntry
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscType

@Composable
fun ArscDetailPanel(
    selectedType: ArscType?,
    selectedTypePkgId: Int,
    selectedEntry: ArscEntry?,
    isEditing: Boolean,
    editingValue: String,
    isModified: Boolean,
    detailSubTab: ArscDetailSubTab,
    typeInfoXml: String,
    typeContentXml: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onEditValueChange: (String) -> Unit,
    onCommitEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onUndo: () -> Unit,
    onDetailSubTabChanged: (ArscDetailSubTab) -> Unit,
    onPreviewFile: (String) -> Unit,
    previewContent: String?,
    previewFilePath: String?,
    previewLoading: Boolean,
    onDismissPreview: () -> Unit,
    onEditXml: () -> Unit = {}
) {
    if (previewContent != null || previewLoading) {
        FilePreviewDialog(
            filePath = previewFilePath,
            content = previewContent,
            loading = previewLoading,
            onDismiss = onDismissPreview
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        when {
            selectedType != null -> {
                TypeDetailHeader(
                    type = selectedType,
                    pkgId = selectedTypePkgId,
                    isModified = isModified,
                    canEditXml = detailSubTab == ArscDetailSubTab.TYPE_CONTENT,
                    onBack = onBack,
                    onEditXml = onEditXml,
                    onUndo = onUndo
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArscDetailSubTab.entries.forEach { subTab ->
                        FilterChip(
                            selected = detailSubTab == subTab,
                            onClick = { onDetailSubTabChanged(subTab) },
                            label = { BasicText(
                                text = subTab.label,
                                style = OinkTheme.textStyles.body.copy(fontSize = 12.sp).copy(color = LocalContentColor.current)
                            ) }
                        )
                    }
                }

                InteractiveXmlCodeView(
                    type = selectedType,
                    subTab = detailSubTab,
                    onPreviewFile = onPreviewFile
                )
            }
            selectedEntry != null -> {
                EntryDetailContent(
                    entry = selectedEntry,
                    isEditing = isEditing,
                    editingValue = editingValue,
                    isModified = isModified,
                    onBack = onBack,
                    onEdit = onEdit,
                    onEditValueChange = onEditValueChange,
                    onCommitEdit = onCommitEdit,
                    onCancelEdit = onCancelEdit,
                    onUndo = onUndo
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BasicText(
                        text = "Select a type or entry",
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeDetailHeader(
    type: ArscType,
    pkgId: Int,
    isModified: Boolean,
    canEditXml: Boolean,
    onBack: () -> Unit,
    onEditXml: () -> Unit,
    onUndo: () -> Unit
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = type.name,
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.accent, fontFamily = FontFamily.Monospace)
                )
                BasicText(
                    text = "Package 0x${Integer.toHexString(pkgId)} · ${type.entries.size} entries",
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                )
            }
            if (canEditXml) {
                if (isModified) {
                    FilledTonalIconButton(
                        onClick = onUndo,
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            modifier = Modifier.height(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                FilledTonalButton(
                    onClick = onEditXml,
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit",
                        modifier = Modifier.height(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    BasicText(
                        text = stringResource(Res.string.arsc_edit_xml),
                        style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current)
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveXmlCodeView(
    type: ArscType,
    subTab: ArscDetailSubTab,
    onPreviewFile: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        BasicText(
            text = "<?xml version='1.0' encoding='utf-8' ?>",
            style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )

        if (subTab == ArscDetailSubTab.TYPE_INFO) {
            BasicText(
                text = "<type id=\"0x${Integer.toHexString(type.id)}\">",
                style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )
            for (entry in type.entries) {
                TypeInfoEntryLine(
                    entry = entry,
                    onCopyId = { id ->
                        clipboardManager.setText(AnnotatedString(id))
                    }
                )
            }
            BasicText(
                text = "</type>",
                style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )
        } else {
            BasicText(
                text = "<resources>",
                style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )
            for (entry in type.entries) {
                ContentEntryLine(
                    entry = entry,
                    tagName = type.name,
                    onCopyId = { id ->
                        clipboardManager.setText(AnnotatedString(id))
                    },
                    onPreviewFile = onPreviewFile
                )
            }
            BasicText(
                text = "</resources>",
                style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )
        }
    }
}

@Composable
private fun TypeInfoEntryLine(
    entry: ArscEntry,
    onCopyId: (String) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Row(modifier = Modifier.padding(vertical = 1.dp)) {
        BasicText(
            text = "    <entry id=\"",
            style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
        BasicText(
            text = "0x${Integer.toHexString(entry.resourceId)}",
            style = xmlTextStyle().copy(color = OinkTheme.colors.accent).copy(fontFamily = FontFamily.Monospace)
        )
        BasicText(
            text = "\" name=\"",
            style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
        Box {
            BasicText(
                text = entry.name,
                modifier = Modifier
                    .clickable { showMenu = true },
                style = xmlTextStyle().copy(
                    color = OinkTheme.colors.accent,
                    textDecoration = TextDecoration.Underline
                ).copy(fontFamily = FontFamily.Monospace)
            )
            LiquidGlassDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                LiquidGlassDropdownMenuItem(
                    text = { BasicText(
                        text = "Copy ID: 0x${Integer.toHexString(entry.resourceId)}",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    onClick = {
                        showMenu = false
                        onCopyId("0x${Integer.toHexString(entry.resourceId)}")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.height(16.dp)
                        )
                    }
                )
            }
        }
        BasicText(
            text = "\" />",
            style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
    }
}

@Composable
private fun ContentEntryLine(
    entry: ArscEntry,
    tagName: String,
    onCopyId: (String) -> Unit,
    onPreviewFile: (String) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val isPathValue = isFilePath(entry.value)

    Row(modifier = Modifier.padding(vertical = 1.dp)) {
        BasicText(
            text = "    <$tagName name=\"",
            style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
        Box {
            BasicText(
                text = entry.name,
                modifier = Modifier
                    .clickable { showMenu = true },
                style = xmlTextStyle().copy(
                    color = OinkTheme.colors.accent,
                    textDecoration = TextDecoration.Underline
                ).copy(fontFamily = FontFamily.Monospace)
            )
            LiquidGlassDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                LiquidGlassDropdownMenuItem(
                    text = { BasicText(
                        text = "Copy ID: 0x${Integer.toHexString(entry.resourceId)}",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    onClick = {
                        showMenu = false
                        onCopyId("0x${Integer.toHexString(entry.resourceId)}")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.height(16.dp)
                        )
                    }
                )
                if (isPathValue) {
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = "Preview: ${entry.value}",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = {
                            showMenu = false
                            onPreviewFile(entry.value)
                        },
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.height(16.dp)
                            )
                        }
                    )
                }
            }
        }
        BasicText(
            text = "\">",
            style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
        BasicText(
            text = escapeXml(entry.value),
            style = xmlTextStyle().copy(
                color = if (isPathValue) OinkTheme.colors.accent
                else OinkTheme.colors.text2
            ).copy(fontFamily = FontFamily.Monospace)
        )
        BasicText(
            text = "</$tagName>",
            style = xmlTextStyle().copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
    }
}

@Composable
private fun xmlTextStyle(): TextStyle {
    return TextStyle(
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = OinkTheme.colors.text
    )
}

private fun isFilePath(value: String): Boolean {
    if (value.startsWith("res/")) return true
    val pathExtensions = listOf(".xml", ".png", ".jpg", ".jpeg", ".gif", ".webp", ".9.png", ".mp4", ".mp3", ".ogg", ".wav", ".otf", ".ttf", ".json")
    return pathExtensions.any { value.endsWith(it, ignoreCase = true) } && value.contains("/")
}

private fun escapeXml(input: String): String {
    return input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}

@Composable
private fun FilePreviewDialog(
    filePath: String?,
    content: String?,
    loading: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            BasicText(
                text = filePath ?: "Preview",
                style = OinkTheme.textStyles.label.copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current),
                maxLines = 2
            )
        },
        text = {
            if (loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                SelectionContainer {
                    BasicText(
                        text = content ?: "",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp)
                            .verticalScroll(rememberScrollState()),
                        style = OinkTheme.textStyles.caption.copy(fontSize = 11.sp, fontFamily = FontFamily.Monospace, lineHeight = 16.sp).copy(color = LocalContentColor.current)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { BasicText(
                text = "Close",
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            ) }
        }
    )
}

@Composable
private fun EntryDetailContent(
    entry: ArscEntry,
    isEditing: Boolean,
    editingValue: String,
    isModified: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onEditValueChange: (String) -> Unit,
    onCommitEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onUndo: () -> Unit
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = entry.name,
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.accent, fontFamily = FontFamily.Monospace)
                )
                BasicText(
                    text = "0x${Integer.toHexString(entry.resourceId)}",
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2, fontFamily = FontFamily.Monospace)
                )
            }
            if (isModified) {
                FilledTonalIconButton(
                    onClick = onUndo,
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        modifier = Modifier.height(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            FilledTonalButton(
                onClick = onEdit,
                enabled = !isEditing,
                modifier = Modifier.height(32.dp)
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Edit",
                    modifier = Modifier.height(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                BasicText(
                    text = "Edit",
                    style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current)
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        DetailRow("Name", entry.name)
        DetailRow("Resource ID", "0x${Integer.toHexString(entry.resourceId)}")
        DetailRow("Index", "${entry.index}")

        Spacer(modifier = Modifier.height(8.dp))

        if (isEditing) {
            BasicText(
                text = "Value",
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = editingValue,
                    onValueChange = onEditValueChange,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = OinkTheme.textStyles.body.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onCommitEdit() })
                )
                TextButton(onClick = onCommitEdit) {
                    BasicText(
                        text = "OK",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
                TextButton(onClick = onCancelEdit) {
                    BasicText(
                        text = "Cancel",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            }
        } else {
            SelectionContainer {
                BasicText(
                    text = entry.value,
                    style = OinkTheme.textStyles.body.copy(color = if (entry.isModified) OinkTheme.colors.danger
                    else OinkTheme.colors.text, fontFamily = FontFamily.Monospace)
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BasicText(
            text = label,
            modifier = Modifier.width(80.dp),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        SelectionContainer {
            BasicText(
                text = value,
                style = OinkTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )
        }
    }
}
