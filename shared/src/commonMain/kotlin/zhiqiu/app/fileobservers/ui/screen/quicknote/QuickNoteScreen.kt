package zhiqiu.app.fileobservers.ui.screen.quicknote

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.confirm
import fileobserverskm.shared.generated.resources.editor_save
import fileobserverskm.shared.generated.resources.parent_dir
import fileobserverskm.shared.generated.resources.quick_text_editor_clear
import fileobserverskm.shared.generated.resources.quick_text_editor_clear_confirm
import fileobserverskm.shared.generated.resources.quick_text_editor_file_name
import fileobserverskm.shared.generated.resources.quick_text_editor_hint
import fileobserverskm.shared.generated.resources.quick_text_editor_save_as
import fileobserverskm.shared.generated.resources.quick_text_editor_save_failed
import fileobserverskm.shared.generated.resources.quick_text_editor_save_path
import fileobserverskm.shared.generated.resources.quick_text_editor_save_success
import fileobserverskm.shared.generated.resources.quick_text_editor_title
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.getDefaultWorkDirPath
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.component.DialogOutlinedInputField
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository

class QuickNoteScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val settingsRepository = LocalSettingsRepository.current
        QuickNoteScreenContent(
            settingsRepository = settingsRepository,
            onBack = { navigator.pop() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickNoteScreenContent(
    settingsRepository: SettingsRepository,
    onBack: () -> Unit
) {
    val viewModel = remember { QuickNoteViewModel() }
    val text by viewModel.text.collectAsState()
    val toastState = rememberCustomToastState()
    var showMenu by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val successTemplate = stringResource(Res.string.quick_text_editor_save_success)
    val failedTemplate = stringResource(Res.string.quick_text_editor_save_failed)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.quick_text_editor_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.parent_dir)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSaveDialog = true }) {
                        Icon(Icons.Default.Save, contentDescription = stringResource(Res.string.editor_save))
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.quick_text_editor_clear)) },
                                onClick = {
                                    showMenu = false
                                    showClearConfirm = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        TextField(
            value = text,
            onValueChange = viewModel::updateText,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            placeholder = { Text(stringResource(Res.string.quick_text_editor_hint)) },
            textStyle = TextStyle(
                fontSize = 15.sp,
                lineHeight = 22.sp
            ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )

        CustomToastHost(toastState = toastState)
    }

    if (showSaveDialog) {
        SaveAsDialog(
            defaultPath = settingsRepository.workDirFirst.ifBlank { getDefaultWorkDirPath() },
            onConfirm = { dir, name ->
                viewModel.saveToFile(dir, name, text) { success, message ->
                    if (success) {
                        toastState.show(successTemplate.format(message))
                        showSaveDialog = false
                    } else {
                        toastState.show(failedTemplate.format(message))
                    }
                }
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    if (showClearConfirm) {
        AppDialog(
            onDismiss = { showClearConfirm = false },
            title = { DialogTitle(stringResource(Res.string.quick_text_editor_clear_confirm)) },
            buttons = {
                DialogTextButton(label = stringResource(Res.string.cancel), onClick = { showClearConfirm = false })
                Spacer(modifier = Modifier.width(8.dp))
                DialogTextButton(label = stringResource(Res.string.confirm), onClick = {
                    viewModel.clearDraft()
                    showClearConfirm = false
                })
            }
        ) {}
    }
}

@Composable
private fun SaveAsDialog(
    defaultPath: String,
    onConfirm: (directory: String, fileName: String) -> Unit,
    onDismiss: () -> Unit
) {
    var directory by remember { mutableStateOf(defaultPath) }
    var fileName by remember { mutableStateOf("note.txt") }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.quick_text_editor_save_as)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogTextButton(
                label = stringResource(Res.string.editor_save),
                onClick = { onConfirm(directory.trim(), fileName.trim()) },
                enabled = directory.isNotBlank() && fileName.isNotBlank()
            )
        }
    ) {
        Column {
            DialogOutlinedInputField(
                value = directory,
                onValueChange = { directory = it },
                label = stringResource(Res.string.quick_text_editor_save_path),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            DialogOutlinedInputField(
                value = fileName,
                onValueChange = { fileName = it },
                label = stringResource(Res.string.quick_text_editor_file_name),
                singleLine = true
            )
        }
    }
}
