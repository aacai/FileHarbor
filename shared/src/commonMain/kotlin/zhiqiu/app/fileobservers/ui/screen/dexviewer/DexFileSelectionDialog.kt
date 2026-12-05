package zhiqiu.app.fileobservers.ui.screen.dexviewer
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.dex_merge_new_file
import fileobserverskm.shared.generated.resources.dex_merge_no_selection
import fileobserverskm.shared.generated.resources.dex_merge_output_name
import fileobserverskm.shared.generated.resources.dex_merge_replace
import fileobserverskm.shared.generated.resources.dex_merge_select
import fileobserverskm.shared.generated.resources.dex_merge_title
import fileobserverskm.shared.generated.resources.dex_select_found
import fileobserverskm.shared.generated.resources.dex_select_parse
import fileobserverskm.shared.generated.resources.dex_select_title
import fileobserverskm.shared.generated.resources.dex_validate_error_title
import fileobserverskm.shared.generated.resources.ok
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import zhiqiu.app.fileobservers.ui.m3.Checkbox
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.structure.SelectionSet
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonState
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogPrimaryButton
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import java.io.File

@Composable
fun DexFileSelectionDialog(
    directoryPath: String,
    fileSizeMap: Map<String, Long> = emptyMap(),
    onDismiss: () -> Unit,
    onConfirm: (selectedFiles: List<String>) -> Unit
) {
    val dexFiles = remember(directoryPath) {
        DexParser.findDexFilesInDirectory(directoryPath)
    }

    var selection by remember {
        mutableStateOf(SelectionSet(dexFiles.map { it.absolutePath }))
    }

    var failedFiles by remember { mutableStateOf<List<DexParser.FailedDexFile>?>(null) }
    var isValidating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (failedFiles != null) {
        DexValidationErrorDialog(
            failedFiles = failedFiles!!,
            onDismiss = { failedFiles = null }
        )
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.dex_select_title)) },
        buttons = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val allPaths = dexFiles.map { it.absolutePath }
                Checkbox(
                    checked = selection.isAllSelected(allPaths),
                    onCheckedChange = {
                        selection = if (it) selection.selectAll(allPaths) else selection.clear()
                    },
                    enabled = !isValidating
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss, enabled = !isValidating)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.dex_select_parse),
                state = if (isValidating) OinkButtonState.Loading else OinkButtonState.Idle,
                onClick = {
                    scope.launch {
                        isValidating = true
                        val selected = selection.selectedKeys().map { File(it) }
                        val result = withContext(Dispatchers.IO) {
                            DexParser.validateDexFiles(selected)
                        }
                        isValidating = false
                        if (result.failedFiles.isEmpty()) {
                            onConfirm(result.validFiles.map { it.absolutePath })
                        } else {
                            failedFiles = result.failedFiles
                        }
                    }
                },
                enabled = !selection.isEmpty() && !isValidating
            )
        }
    ) {
        BasicText(
            text = stringResource(Res.string.dex_select_found, dexFiles.size),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(modifier = Modifier.height(300.dp)) {
            items(dexFiles) { file ->
                val isSelected = selection.isSelected(file.absolutePath)
                val fileSize = fileSizeMap[file.name] ?: file.length()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selection = selection.toggle(file.absolutePath)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { checked ->
                            selection = if (checked) {
                                selection.select(file.absolutePath)
                            } else {
                                selection.deselect(file.absolutePath)
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicText(
                        text = file.name,
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    BasicText(
                        text = fileSize.formatFileSize(),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                }
            }
        }
    }
}

@Composable
private fun DexValidationErrorDialog(
    failedFiles: List<DexParser.FailedDexFile>,
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.dex_validate_error_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.ok), onClick = onDismiss)
        }
    ) {
        LazyColumn(modifier = Modifier.height(200.dp)) {
            items(failedFiles) { failed ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    BasicText(
                        text = failed.file.name,
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)
                    )
                    BasicText(
                        text = failed.reason,
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                }
            }
        }
    }
}

@Composable
fun DexMergeDialog(
    directoryPath: String,
    onDismiss: () -> Unit,
    onMerge: (selectedFiles: List<File>, replaceSource: Boolean, outputName: String) -> Unit
) {
    val dexFiles = remember(directoryPath) {
        DexParser.findDexFilesInDirectory(directoryPath)
    }

    var selection by remember {
        mutableStateOf(SelectionSet(dexFiles.map { it.absolutePath }))
    }
    var replaceSource by remember { mutableStateOf(false) }
    var outputName by remember { mutableStateOf("classes.dex") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val noSelectionMsg = stringResource(Res.string.dex_merge_no_selection)

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.dex_merge_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.dex_merge_title),
                onClick = {
                    val selected = selection.selectedKeys().map { File(it) }
                    if (selected.size < 2) {
                        errorMsg = noSelectionMsg
                        return@DialogPrimaryButton
                    }
                    val name = if (replaceSource) selected.first().name else outputName
                    onMerge(selected, replaceSource, name)
                },
                enabled = selection.size >= 2
            )
        }
    ) {
        BasicText(
            text = stringResource(Res.string.dex_merge_select),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (dexFiles.size < 2) {
            BasicText(
                text = stringResource(Res.string.dex_merge_no_selection),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)
            )
        } else {
            LazyColumn(modifier = Modifier.height(200.dp)) {
                items(dexFiles) { file ->
                    val isSelected = selection.isSelected(file.absolutePath)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selection = selection.toggle(file.absolutePath)
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                selection = if (checked) {
                                    selection.select(file.absolutePath)
                                } else {
                                    selection.deselect(file.absolutePath)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicText(
                            text = "${file.name} (${file.length().formatFileSize()})",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { replaceSource = true }
            ) {
                RadioButton(selected = replaceSource, onClick = { replaceSource = true })
                Spacer(modifier = Modifier.width(4.dp))
                BasicText(
                    text = stringResource(Res.string.dex_merge_replace),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { replaceSource = false }
            ) {
                RadioButton(selected = !replaceSource, onClick = { replaceSource = false })
                Spacer(modifier = Modifier.width(4.dp))
                BasicText(
                    text = stringResource(Res.string.dex_merge_new_file),
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            }

            if (!replaceSource) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = outputName,
                    onValueChange = { outputName = it },
                    label = { BasicText(
                        text = stringResource(Res.string.dex_merge_output_name),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            errorMsg?.let {
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = it,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                )
            }
        }
    }
}
