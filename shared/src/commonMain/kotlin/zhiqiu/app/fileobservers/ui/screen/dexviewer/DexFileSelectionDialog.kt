package zhiqiu.app.fileobservers.ui.screen.dexviewer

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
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
import zhiqiu.app.fileobservers.core.util.formatFileSize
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

    var selectedFiles by remember {
        mutableStateOf(dexFiles.map { it.absolutePath }.toSet())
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
                Checkbox(
                    checked = selectedFiles.size == dexFiles.size,
                    onCheckedChange = {
                        selectedFiles = if (selectedFiles.size == dexFiles.size) {
                            emptySet()
                        } else {
                            dexFiles.map { it.absolutePath }.toSet()
                        }
                    },
                    enabled = !isValidating
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss, enabled = !isValidating)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = if (isValidating) "" else stringResource(Res.string.dex_select_parse),
                onClick = {
                    scope.launch {
                        isValidating = true
                        val selected = selectedFiles.map { File(it) }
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
                enabled = selectedFiles.isNotEmpty() && !isValidating
            ) {
                if (isValidating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(Res.string.dex_select_parse))
                }
            }
        }
    ) {
        Text(
            text = stringResource(Res.string.dex_select_found, dexFiles.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(modifier = Modifier.height(300.dp)) {
            items(dexFiles) { file ->
                val isSelected = file.absolutePath in selectedFiles
                val fileSize = fileSizeMap[file.name] ?: file.length()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedFiles = if (isSelected) {
                                selectedFiles - file.absolutePath
                            } else {
                                selectedFiles + file.absolutePath
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { checked ->
                            selectedFiles = if (checked) {
                                selectedFiles + file.absolutePath
                            } else {
                                selectedFiles - file.absolutePath
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = fileSize.formatFileSize(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    Text(
                        text = failed.file.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = failed.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

    var selectedFiles by remember {
        mutableStateOf(dexFiles.map { it.absolutePath }.toSet())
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
                    val selected = selectedFiles.map { File(it) }
                    if (selected.size < 2) {
                        errorMsg = noSelectionMsg
                        return@DialogPrimaryButton
                    }
                    val name = if (replaceSource) selected.first().name else outputName
                    onMerge(selected, replaceSource, name)
                },
                enabled = selectedFiles.size >= 2
            )
        }
    ) {
        Text(
            text = stringResource(Res.string.dex_merge_select),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (dexFiles.size < 2) {
            Text(
                text = stringResource(Res.string.dex_merge_no_selection),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        } else {
            LazyColumn(modifier = Modifier.height(200.dp)) {
                items(dexFiles) { file ->
                    val isSelected = file.absolutePath in selectedFiles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedFiles = if (isSelected) {
                                    selectedFiles - file.absolutePath
                                } else {
                                    selectedFiles + file.absolutePath
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                selectedFiles = if (checked) {
                                    selectedFiles + file.absolutePath
                                } else {
                                    selectedFiles - file.absolutePath
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${file.name} (${file.length().formatFileSize()})",
                            style = MaterialTheme.typography.bodyMedium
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
                Text(stringResource(Res.string.dex_merge_replace))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { replaceSource = false }
            ) {
                RadioButton(selected = !replaceSource, onClick = { replaceSource = false })
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(Res.string.dex_merge_new_file))
            }

            if (!replaceSource) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = outputName,
                    onValueChange = { outputName = it },
                    label = { Text(stringResource(Res.string.dex_merge_output_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            errorMsg?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}