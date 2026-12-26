package zhiqiu.app.fileharbor.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.apk_sign_v1
import fileharbor.shared.generated.resources.apk_sign_v2
import fileharbor.shared.generated.resources.apk_sign_v3
import fileharbor.shared.generated.resources.delete
import fileharbor.shared.generated.resources.keystore_create
import fileharbor.shared.generated.resources.keystore_debug_default
import fileharbor.shared.generated.resources.keystore_delete
import fileharbor.shared.generated.resources.keystore_delete_confirm
import fileharbor.shared.generated.resources.keystore_details
import fileharbor.shared.generated.resources.keystore_edit
import fileharbor.shared.generated.resources.keystore_import_jks
import fileharbor.shared.generated.resources.keystore_select
import fileharbor.shared.generated.resources.keystore_status_locked
import fileharbor.shared.generated.resources.keystore_unlock
import fileharbor.shared.generated.resources.settings_signature_manager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.ApkCertDetails
import zhiqiu.app.fileharbor.core.util.ApkSigner
import zhiqiu.app.fileharbor.data.KeystoreInfo
import zhiqiu.app.fileharbor.data.KeystoreType
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.ui.component.ConfirmDialog
import zhiqiu.app.fileharbor.ui.component.DialogCheckboxRow
import zhiqiu.app.fileharbor.ui.component.JksCreateDialog
import zhiqiu.app.fileharbor.ui.component.JksImportDialog
import zhiqiu.app.fileharbor.ui.component.KeystoreDetailsDialog
import zhiqiu.app.fileharbor.ui.component.KeystoreEditDialog
import zhiqiu.app.fileharbor.ui.component.Pk8PemImportDialog
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.TextButton
import zhiqiu.app.fileharbor.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.EditorToolbar
import zhiqiu.app.fileharbor.ui.screen.texteditor.components.EditorToolbarTitle
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@Composable
internal fun SignatureManagementScreen(settings: SettingsRepository, onBack: () -> Unit) {
    val repository = LocalKeystoreRepository.current
    val keys by repository.keystores.collectAsState()
    val selected by repository.activeKeystore.collectAsState()
    val v1 by settings.apkSignV1.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val v2 by settings.apkSignV2.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val v3 by settings.apkSignV3.collectAsState(initial = SettingsRepository.VALUE_TRUE)
    val scope = rememberCoroutineScope()
    var importStore by remember { mutableStateOf(false) }
    var importPair by remember { mutableStateOf(false) }
    var createStore by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<KeystoreInfo?>(null) }
    var detailCert by remember { mutableStateOf<ApkCertDetails?>(null) }
    var edit by remember { mutableStateOf<KeystoreInfo?>(null) }
    var unlock by remember { mutableStateOf<KeystoreInfo?>(null) }
    var remove by remember { mutableStateOf<KeystoreInfo?>(null) }

    LaunchedEffect(details) {
        val key = details
        detailCert = if (key == null || key.locked) null else withContext(Dispatchers.IO) {
            ApkSigner.getKeystoreCertDetails(key)
        }
    }

    Column(Modifier.fillMaxSize()) {
        EditorToolbar(
            onBack = onBack,
            title = { EditorToolbarTitle(stringResource(Res.string.settings_signature_manager)) },
        ) {}
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { importStore = true }) {
                    BasicText(stringResource(Res.string.keystore_import_jks), style = OinkTheme.textStyles.body)
                }
                TextButton(onClick = { importPair = true }) {
                    BasicText("PK8 + X.509", style = OinkTheme.textStyles.body)
                }
                TextButton(onClick = { createStore = true }) {
                    BasicText(stringResource(Res.string.keystore_create), style = OinkTheme.textStyles.body)
                }
            }
            DialogCheckboxRow(selected == null, { scope.launch { repository.setActiveKeystore(null) } },
                stringResource(Res.string.keystore_debug_default))
            for (key in keys) {
                val label = if (key.type == KeystoreType.PK8_PEM) "PK8 + X.509" else key.type.name
                val status = buildString {
                    append(label).append(" · ").append(key.alias)
                    if (key.locked) append(" · ").append(stringResource(Res.string.keystore_status_locked))
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            BasicText(key.name, style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text))
                            BasicText(status, style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { details = key }, modifier = Modifier.weight(1f)) {
                            BasicText(stringResource(Res.string.keystore_details), style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent))
                        }
                        TextButton(onClick = { edit = key }, modifier = Modifier.weight(1f)) {
                            BasicText(stringResource(Res.string.keystore_edit), style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent))
                        }
                        TextButton(onClick = {
                            if (key.locked) unlock = key else scope.launch { repository.setActiveKeystore(key.id) }
                        }, modifier = Modifier.weight(1f)) {
                            BasicText(
                                if (key.locked) stringResource(Res.string.keystore_unlock)
                                else if (selected?.id == key.id) "✓" else stringResource(Res.string.keystore_select),
                                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent),
                            )
                        }
                        TextButton(onClick = { remove = key }, modifier = Modifier.weight(1f)) {
                            BasicText(stringResource(Res.string.delete), style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger))
                        }
                    }
                }
            }
            HorizontalDivider()
            val enableV1 = v1 == SettingsRepository.VALUE_TRUE
            val enableV2 = v2 == SettingsRepository.VALUE_TRUE
            val enableV3 = v3 == SettingsRepository.VALUE_TRUE
            DialogCheckboxRow(enableV1, { if (it || enableV2 || enableV3) scope.launch { settings.setApkSignV1(it) } },
                stringResource(Res.string.apk_sign_v1))
            DialogCheckboxRow(enableV2, { if (it || enableV1 || enableV3) scope.launch { settings.setApkSignV2(it) } },
                stringResource(Res.string.apk_sign_v2))
            DialogCheckboxRow(enableV3, { if (it || enableV1 || enableV2) scope.launch { settings.setApkSignV3(it) } },
                stringResource(Res.string.apk_sign_v3))
        }
    }

    if (importStore || unlock != null) {
        JksImportDialog(unlock?.filePath, onConfirm = { key ->
            scope.launch {
                if (unlock != null) repository.unlockKeystore(unlock!!.id, key.storePassword, key.keyPassword)
                else repository.addKeystore(key)
            }
            importStore = false
            unlock = null
        }, onDismiss = {
            importStore = false
            unlock = null
        }, existing = unlock)
    }
    if (importPair) {
        Pk8PemImportDialog(onConfirm = { key ->
            scope.launch { repository.addKeystore(key) }
            importPair = false
        }, onDismiss = { importPair = false })
    }
    if (createStore) {
        JksCreateDialog(onConfirm = { key ->
            scope.launch { repository.addKeystore(key) }
            createStore = false
        }, onDismiss = { createStore = false })
    }
    details?.let { key ->
        KeystoreDetailsDialog(
            key = key,
            isActive = selected?.id == key.id,
            certDetails = detailCert,
            onEdit = { details = null; edit = key },
            onSelect = {
                scope.launch {
                    if (key.locked) unlock = key else repository.setActiveKeystore(key.id)
                }
                details = null
            },
            onDismiss = { details = null },
        )
    }
    edit?.let { key ->
        KeystoreEditDialog(
            key = key,
            onConfirm = { updated ->
                scope.launch { repository.updateKeystore(key.id) { updated } }
                edit = null
            },
            onDismiss = { edit = null },
        )
    }
    remove?.let { key ->
        ConfirmDialog(
            title = stringResource(Res.string.keystore_delete),
            message = stringResource(Res.string.keystore_delete_confirm, key.name),
            confirmLabel = stringResource(Res.string.delete),
            onConfirm = {
                scope.launch { repository.removeKeystore(key.id) }
                remove = null
            },
            onDismiss = { remove = null },
            isDestructive = true,
        )
    }
}
