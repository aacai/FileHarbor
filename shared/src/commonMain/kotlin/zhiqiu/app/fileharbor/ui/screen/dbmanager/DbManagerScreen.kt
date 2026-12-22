package zhiqiu.app.fileharbor.ui.screen.dbmanager

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.db_add_connection
import fileharbor.shared.generated.resources.db_connections
import fileharbor.shared.generated.resources.db_database
import fileharbor.shared.generated.resources.db_delete
import fileharbor.shared.generated.resources.db_host
import fileharbor.shared.generated.resources.db_manager_title
import fileharbor.shared.generated.resources.db_password
import fileharbor.shared.generated.resources.db_port
import fileharbor.shared.generated.resources.db_type_mysql
import fileharbor.shared.generated.resources.db_type_postgresql
import fileharbor.shared.generated.resources.db_type_sqlite
import fileharbor.shared.generated.resources.db_user
import fileharbor.shared.generated.resources.db_name
import fileharbor.shared.generated.resources.db_no_connections
import fileharbor.shared.generated.resources.db_no_recent
import fileharbor.shared.generated.resources.db_open_file
import fileharbor.shared.generated.resources.db_path
import fileharbor.shared.generated.resources.db_recent_files
import fileharbor.shared.generated.resources.db_remote_soon
import fileharbor.shared.generated.resources.db_save
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.data.DbConnectionEntity
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.m3.Button
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.OutlinedButton
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextField
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.m3.Text
import zhiqiu.app.fileharbor.ui.m3.TextButton
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import zhiqiu.app.fileharbor.ui.navigation.LocalDbManagerRepository
import zhiqiu.app.fileharbor.ui.screen.lan.components.rememberFilePickerLauncher

@Composable
fun DbManagerScreenContent(
    onBack: () -> Unit,
    onOpenSqliteFile: (String) -> Unit,
    onOpenConnection: (String) -> Unit = {},
) {
    val repository = LocalDbManagerRepository.current
    val connections by repository.connections.collectAsState()
    val recentFiles by repository.recentFiles.collectAsState()
    val scope = rememberCoroutineScope()

    var showAddDialog by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }
    var draftType by remember { mutableStateOf("sqlite") }
    var draftPath by remember { mutableStateOf("") }
    var draftHost by remember { mutableStateOf("") }
    var draftPort by remember { mutableStateOf("") }
    var draftDatabase by remember { mutableStateOf("") }
    var draftUser by remember { mutableStateOf("") }
    var draftPassword by remember { mutableStateOf("") }

    val addLabel = stringResource(Res.string.db_add_connection)
    val openLabel = stringResource(Res.string.db_open_file)
    val picker = rememberFilePickerLauncher { picked ->
        if (picked != null) draftPath = picked.path
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.db_manager_title), style = OinkTheme.textStyles.body) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = { picker.launch() }) { Text(openLabel) }
                    IconButton(onClick = {
                        draftName = ""
                        draftType = "sqlite"
                        draftPath = ""
                        draftHost = ""
                        draftPort = ""
                        draftDatabase = ""
                        draftUser = ""
                        draftPassword = ""
                        showAddDialog = true
                    }) {
                        Icon(Icons.Outlined.Add, contentDescription = addLabel)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
        ) {
            SectionTitle(stringResource(Res.string.db_connections))
            if (connections.isEmpty()) {
                Text(
                    text = stringResource(Res.string.db_no_connections),
                    style = OinkTheme.textStyles.body,
                    color = OinkTheme.colors.text2,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                connections.forEach { connection ->
                    ConnectionRow(
                        connection = connection,
                        onOpen = {
                            if (connection.type == "sqlite" && connection.path.isNotBlank()) {
                                scope.launch { repository.touchConnection(connection.id) }
                                onOpenSqliteFile(connection.path)
                            } else {
                                onOpenConnection(connection.id)
                            }
                        },
                        onDelete = {
                            scope.launch { repository.removeConnection(connection.id) }
                        },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle(stringResource(Res.string.db_recent_files))
            if (recentFiles.isEmpty()) {
                Text(
                    text = stringResource(Res.string.db_no_recent),
                    style = OinkTheme.textStyles.body,
                    color = OinkTheme.colors.text2,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                recentFiles.forEach { recent ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSqliteFile(recent.path) }
                            .padding(vertical = 10.dp),
                    ) {
                        Text(
                            text = recent.name,
                            style = OinkTheme.textStyles.body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = recent.path,
                            style = OinkTheme.textStyles.caption,
                            color = OinkTheme.colors.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                    HorizontalDivider()
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle(stringResource(Res.string.db_remote_soon))
        }
    }

    if (showAddDialog) {
        AppDialog(
            onDismiss = { showAddDialog = false },
            title = { Text(addLabel, style = OinkTheme.textStyles.body) },
            buttons = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(Res.string.cancel)) }
                Button(onClick = {
                    val valid = draftName.isNotBlank() &&
                        (if (draftType == "sqlite") draftPath.isNotBlank() else draftHost.isNotBlank())
                    if (valid) {
                        scope.launch {
                            repository.addConnection(
                                DbConnectionEntity(
                                    name = draftName,
                                    type = draftType,
                                    path = draftPath,
                                    host = draftHost,
                                    port = draftPort.toIntOrNull() ?: 0,
                                    database = draftDatabase,
                                    username = draftUser,
                                    password = draftPassword,
                                ),
                            )
                        }
                        showAddDialog = false
                    }
                }) { Text(stringResource(Res.string.db_save)) }
            },
        ) {
            OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it },
                label = { Text(stringResource(Res.string.db_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            Row {
                listOf(
                    "sqlite" to stringResource(Res.string.db_type_sqlite),
                    "mysql" to stringResource(Res.string.db_type_mysql),
                    "postgresql" to stringResource(Res.string.db_type_postgresql),
                ).forEach { (type, label) ->
                    TextButton(onClick = { draftType = type }) {
                        Text(label, color = if (draftType == type) OinkTheme.colors.accent else OinkTheme.colors.text2)
                    }
                }
            }
            if (draftType == "sqlite") {
                OutlinedTextField(
                    value = draftPath,
                    onValueChange = { draftPath = it },
                    label = { Text(stringResource(Res.string.db_path)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { picker.launch() }) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(openLabel)
                }
            } else {
                OutlinedTextField(
                    value = draftHost,
                    onValueChange = { draftHost = it },
                    label = { Text(stringResource(Res.string.db_host)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftPort,
                    onValueChange = { draftPort = it },
                    label = { Text(stringResource(Res.string.db_port)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftDatabase,
                    onValueChange = { draftDatabase = it },
                    label = { Text(stringResource(Res.string.db_database)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftUser,
                    onValueChange = { draftUser = it },
                    label = { Text(stringResource(Res.string.db_user)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftPassword,
                    onValueChange = { draftPassword = it },
                    label = { Text(stringResource(Res.string.db_password)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = OinkTheme.textStyles.label, color = OinkTheme.colors.text2)
    Spacer(Modifier.height(6.dp))
    HorizontalDivider()
}

@Composable
private fun ConnectionRow(
    connection: DbConnectionEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = connection.path.isNotBlank(), onClick = onOpen)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = connection.name,
                style = OinkTheme.textStyles.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (connection.type == "sqlite") {
                    connection.path.ifBlank { stringResource(Res.string.db_remote_soon) }
                } else {
                    "${connection.host}:${connection.port}/${connection.database}"
                },
                style = OinkTheme.textStyles.caption,
                color = OinkTheme.colors.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(Res.string.db_delete))
        }
    }
    HorizontalDivider()
}
