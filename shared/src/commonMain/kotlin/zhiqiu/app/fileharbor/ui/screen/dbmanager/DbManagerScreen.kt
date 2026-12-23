package zhiqiu.app.fileharbor.ui.screen.dbmanager

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import fileharbor.shared.generated.resources.db_database_placeholder
import fileharbor.shared.generated.resources.db_delete
import fileharbor.shared.generated.resources.db_delete_success
import fileharbor.shared.generated.resources.db_host
import fileharbor.shared.generated.resources.db_host_placeholder
import fileharbor.shared.generated.resources.db_invalid_port
import fileharbor.shared.generated.resources.db_manager_title
import fileharbor.shared.generated.resources.db_name
import fileharbor.shared.generated.resources.db_name_placeholder
import fileharbor.shared.generated.resources.db_name_required
import fileharbor.shared.generated.resources.db_no_connections
import fileharbor.shared.generated.resources.db_no_recent
import fileharbor.shared.generated.resources.db_open_file
import fileharbor.shared.generated.resources.db_password
import fileharbor.shared.generated.resources.db_password_placeholder
import fileharbor.shared.generated.resources.db_path
import fileharbor.shared.generated.resources.db_path_placeholder
import fileharbor.shared.generated.resources.db_path_required
import fileharbor.shared.generated.resources.db_host_required
import fileharbor.shared.generated.resources.db_port
import fileharbor.shared.generated.resources.db_port_placeholder
import fileharbor.shared.generated.resources.db_recent_files
import fileharbor.shared.generated.resources.db_save
import fileharbor.shared.generated.resources.db_save_failed
import fileharbor.shared.generated.resources.db_save_success
import fileharbor.shared.generated.resources.db_test_connection
import fileharbor.shared.generated.resources.db_test_failed
import fileharbor.shared.generated.resources.db_test_success
import fileharbor.shared.generated.resources.db_testing
import fileharbor.shared.generated.resources.db_type_mysql
import fileharbor.shared.generated.resources.db_type_postgresql
import fileharbor.shared.generated.resources.db_type_sqlite
import fileharbor.shared.generated.resources.db_user
import fileharbor.shared.generated.resources.db_user_placeholder
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.overlay.OinkToastVariant
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.app.fileharbor.data.DbConnectionEntity
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.rememberCustomToastState
import zhiqiu.app.fileharbor.ui.m3.Button
import zhiqiu.app.fileharbor.ui.m3.CircularProgressIndicator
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
    val toast = rememberCustomToastState()

    var showAddDialog by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }
    var draftType by remember { mutableStateOf("sqlite") }
    var draftPath by remember { mutableStateOf("") }
    var draftHost by remember { mutableStateOf(defaultHost("mysql")) }
    var draftPort by remember { mutableStateOf(defaultPort("mysql")) }
    var draftDatabase by remember { mutableStateOf("") }
    var draftUser by remember { mutableStateOf(defaultUser("mysql")) }
    var draftPassword by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var inlineStatus by remember { mutableStateOf<Pair<String, OinkToastVariant>?>(null) }

    val addLabel = stringResource(Res.string.db_add_connection)
    val openLabel = stringResource(Res.string.db_open_file)
    val saveSuccess = stringResource(Res.string.db_save_success)
    val saveFailed = stringResource(Res.string.db_save_failed)
    val deleteSuccess = stringResource(Res.string.db_delete_success)
    val testSuccess = stringResource(Res.string.db_test_success)
    val testFailed = stringResource(Res.string.db_test_failed)
    val nameRequired = stringResource(Res.string.db_name_required)
    val pathRequired = stringResource(Res.string.db_path_required)
    val hostRequired = stringResource(Res.string.db_host_required)
    val invalidPort = stringResource(Res.string.db_invalid_port)
    val picker = rememberFilePickerLauncher { picked ->
        if (picked != null) draftPath = picked.path
    }

    fun resetDraft() {
        draftName = ""
        draftType = "sqlite"
        draftPath = ""
        draftHost = defaultHost("mysql")
        draftPort = defaultPort("mysql")
        draftDatabase = ""
        draftUser = defaultUser("mysql")
        draftPassword = ""
        inlineStatus = null
        testing = false
    }

    fun draftConnection(): DbConnectionEntity = DbConnectionEntity(
        name = draftName.trim(),
        type = draftType,
        path = draftPath.trim(),
        host = draftHost.trim(),
        port = draftPort.trim().toIntOrNull() ?: 0,
        database = draftDatabase.trim(),
        username = draftUser.trim(),
        password = draftPassword,
    )

    fun validateDraft(): String? = when {
        draftName.isBlank() -> nameRequired
        draftType == "sqlite" && draftPath.isBlank() -> pathRequired
        draftType != "sqlite" && draftHost.isBlank() -> hostRequired
        draftType != "sqlite" && draftPort.trim().toIntOrNull() !in 1..65535 -> invalidPort
        else -> null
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
                        resetDraft()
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
                                scope.launch { runCatching { repository.touchConnection(connection.id) } }
                                onOpenSqliteFile(connection.path)
                            } else {
                                onOpenConnection(connection.id)
                            }
                        },
                        onDelete = {
                            scope.launch {
                                runCatching { repository.removeConnection(connection.id) }
                                    .onSuccess { toast.show(deleteSuccess) }
                                    .onFailure { toast.show(it.message ?: saveFailed, OinkToastVariant.Danger) }
                            }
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
        }
    }

    if (showAddDialog) {
        AppDialog(
            onDismiss = { showAddDialog = false },
            scrollContent = true,
            title = { Text(addLabel, style = OinkTheme.textStyles.body) },
            buttons = {
                TextButton(onClick = { showAddDialog = false }) { Text(stringResource(Res.string.cancel)) }
                TextButton(
                    enabled = !testing,
                    onClick = {
                        val error = validateDraft()
                        if (error != null) {
                            inlineStatus = error to OinkToastVariant.Danger
                            return@TextButton
                        }
                        testing = true
                        inlineStatus = null
                        scope.launch {
                            val result = repository.testConnection(draftConnection())
                            testing = false
                            result.fold(
                                onSuccess = {
                                    inlineStatus = testSuccess to OinkToastVariant.Success
                                    toast.show(testSuccess, OinkToastVariant.Success)
                                },
                                onFailure = { throwable ->
                                    val message = throwable.message ?: testFailed
                                    inlineStatus = "$testFailed：$message" to OinkToastVariant.Danger
                                    toast.show("$testFailed：$message", OinkToastVariant.Danger)
                                },
                            )
                        }
                    },
                ) { Text(stringResource(Res.string.db_test_connection)) }
                Button(
                    enabled = !testing,
                    onClick = {
                        val error = validateDraft()
                        if (error != null) {
                            inlineStatus = error to OinkToastVariant.Danger
                            return@Button
                        }
                        scope.launch {
                            runCatching { repository.addConnection(draftConnection()) }
                                .onSuccess {
                                    toast.show(saveSuccess, OinkToastVariant.Success)
                                    showAddDialog = false
                                }
                                .onFailure { throwable ->
                                    val message = "$saveFailed：${throwable.message ?: ""}"
                                    inlineStatus = message to OinkToastVariant.Danger
                                    toast.show(message, OinkToastVariant.Danger)
                                }
                        }
                    },
                ) { Text(stringResource(Res.string.db_save)) }
            },
        ) {
            Column(modifier = Modifier.fillMaxWidth().imePadding()) {
                if (testing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.height(16.dp).width(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.db_testing), style = OinkTheme.textStyles.caption, color = OinkTheme.colors.text2)
                    }
                    Spacer(Modifier.height(OinkMetrics.Space2))
                }
                inlineStatus?.let { (message, variant) ->
                    Text(
                        text = message,
                        style = OinkTheme.textStyles.caption,
                        color = if (variant == OinkToastVariant.Danger) OinkTheme.colors.danger else OinkTheme.colors.accent,
                        modifier = Modifier.padding(bottom = OinkMetrics.Space2),
                    )
                }
                DbField(
                    label = stringResource(Res.string.db_name),
                    value = draftName,
                    onValueChange = { draftName = it; inlineStatus = null },
                    placeholder = stringResource(Res.string.db_name_placeholder),
                )
                Spacer(Modifier.height(OinkMetrics.Space2))
                Row {
                    listOf(
                        "sqlite" to stringResource(Res.string.db_type_sqlite),
                        "mysql" to stringResource(Res.string.db_type_mysql),
                        "postgresql" to stringResource(Res.string.db_type_postgresql),
                    ).forEach { (type, label) ->
                        TextButton(onClick = {
                            if (draftType != type) {
                                val previous = draftType
                                if (draftHost.isBlank() || draftHost == defaultHost(previous)) draftHost = defaultHost(type)
                                if (draftPort.isBlank() || draftPort == defaultPort(previous)) draftPort = defaultPort(type)
                                if (draftUser.isBlank() || draftUser == defaultUser(previous)) draftUser = defaultUser(type)
                                draftType = type
                                inlineStatus = null
                            }
                        }) {
                            Text(label, color = if (draftType == type) OinkTheme.colors.accent else OinkTheme.colors.text2)
                        }
                    }
                }
                Spacer(Modifier.height(OinkMetrics.Space1))
                if (draftType == "sqlite") {
                    DbField(
                        label = stringResource(Res.string.db_path),
                        value = draftPath,
                        onValueChange = { draftPath = it; inlineStatus = null },
                        placeholder = stringResource(Res.string.db_path_placeholder),
                    )
                    Spacer(Modifier.height(OinkMetrics.Space2))
                    OutlinedButton(onClick = { picker.launch() }) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(openLabel)
                    }
                } else {
                    DbField(
                        label = stringResource(Res.string.db_host),
                        value = draftHost,
                        onValueChange = { draftHost = it; inlineStatus = null },
                        placeholder = stringResource(Res.string.db_host_placeholder),
                    )
                    Spacer(Modifier.height(OinkMetrics.Space2))
                    DbField(
                        label = stringResource(Res.string.db_port),
                        value = draftPort,
                        onValueChange = { draftPort = it; inlineStatus = null },
                        placeholder = stringResource(Res.string.db_port_placeholder),
                    )
                    Spacer(Modifier.height(OinkMetrics.Space2))
                    DbField(
                        label = stringResource(Res.string.db_database),
                        value = draftDatabase,
                        onValueChange = { draftDatabase = it; inlineStatus = null },
                        placeholder = stringResource(Res.string.db_database_placeholder),
                    )
                    Spacer(Modifier.height(OinkMetrics.Space2))
                    DbField(
                        label = stringResource(Res.string.db_user),
                        value = draftUser,
                        onValueChange = { draftUser = it; inlineStatus = null },
                        placeholder = stringResource(Res.string.db_user_placeholder),
                    )
                    Spacer(Modifier.height(OinkMetrics.Space2))
                    DbField(
                        label = stringResource(Res.string.db_password),
                        value = draftPassword,
                        onValueChange = { draftPassword = it; inlineStatus = null },
                        placeholder = stringResource(Res.string.db_password_placeholder),
                    )
                }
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
            .clickable(
                enabled = connection.type != "sqlite" || connection.path.isNotBlank(),
                onClick = onOpen,
            )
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
                    connection.path
                } else {
                    "${connection.host}:${connection.port}" +
                        (connection.database.ifBlank { "" }.let { if (it.isBlank()) "" else "/$it" })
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

@Composable
private fun DbField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String? = null,
) {
    Text(label, style = OinkTheme.textStyles.label, color = OinkTheme.colors.text2)
    Spacer(Modifier.height(OinkMetrics.Space1))
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholderText = placeholder,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}

private fun defaultHost(type: String): String = "127.0.0.1"

private fun defaultPort(type: String): String = if (type == "postgresql") "5432" else "3306"

private fun defaultUser(type: String): String = if (type == "postgresql") "postgres" else "root"
