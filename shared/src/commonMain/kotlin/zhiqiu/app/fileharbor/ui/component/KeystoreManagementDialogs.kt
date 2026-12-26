package zhiqiu.app.fileharbor.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.apk_signature_cert_issuer
import fileharbor.shared.generated.resources.apk_signature_cert_sha256
import fileharbor.shared.generated.resources.apk_signature_cert_subject
import fileharbor.shared.generated.resources.apk_signature_cert_valid_from
import fileharbor.shared.generated.resources.apk_signature_cert_valid_until
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.copied_to_clipboard
import fileharbor.shared.generated.resources.keystore_alias
import fileharbor.shared.generated.resources.keystore_cert_hint_locked
import fileharbor.shared.generated.resources.keystore_cert_none
import fileharbor.shared.generated.resources.keystore_cert_path
import fileharbor.shared.generated.resources.keystore_details
import fileharbor.shared.generated.resources.keystore_edit
import fileharbor.shared.generated.resources.keystore_edit_title
import fileharbor.shared.generated.resources.keystore_file_path
import fileharbor.shared.generated.resources.keystore_key_password
import fileharbor.shared.generated.resources.keystore_name
import fileharbor.shared.generated.resources.keystore_password_keep_hint
import fileharbor.shared.generated.resources.keystore_select
import fileharbor.shared.generated.resources.keystore_status
import fileharbor.shared.generated.resources.keystore_status_active
import fileharbor.shared.generated.resources.keystore_status_locked
import fileharbor.shared.generated.resources.keystore_status_unlocked
import fileharbor.shared.generated.resources.keystore_store_password
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.util.ApkCertDetails
import zhiqiu.app.fileharbor.data.KeystoreInfo
import zhiqiu.app.fileharbor.data.KeystoreType
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

/** 查看已导入签名数据的元信息与签名证书详情。 */
@Composable
internal fun KeystoreDetailsDialog(
    key: KeystoreInfo,
    isActive: Boolean,
    certDetails: ApkCertDetails?,
    onEdit: () -> Unit,
    onSelect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val copiedMsg = stringResource(Res.string.copied_to_clipboard)
    val typeLabel = if (key.type == KeystoreType.PK8_PEM) "PK8 + X.509" else key.type.name

    @Composable
    fun DetailRow(label: String, value: String, copyable: Boolean = true) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (copyable) Modifier.clickable {
                    clipboard.setText(AnnotatedString(value))
                    AppToast.state.show(copiedMsg)
                } else Modifier)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            BasicText(
                text = label,
                modifier = Modifier.width(76.dp),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
            )
            BasicText(
                text = value,
                modifier = Modifier.weight(1f),
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.keystore_details)) },
        scrollContent = true,
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogTextButton(label = stringResource(Res.string.keystore_edit), onClick = onEdit)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(label = stringResource(Res.string.keystore_select), onClick = onSelect)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DetailRow(stringResource(Res.string.keystore_name), key.name)
            DetailRow(stringResource(Res.string.keystore_alias), key.alias)
            DetailRow(stringResource(Res.string.keystore_status), buildString {
                append(if (isActive) stringResource(Res.string.keystore_status_active)
                       else stringResource(Res.string.keystore_status_unlocked))
                if (key.locked) append(" · ").append(stringResource(Res.string.keystore_status_locked))
            }, copyable = false)
            DetailRow(stringResource(Res.string.keystore_file_path), "${typeLabel} · ${key.filePath}")
            key.certificatePath?.let {
                DetailRow(stringResource(Res.string.keystore_cert_path), it)
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            when {
                certDetails != null -> {
                    DetailRow(stringResource(Res.string.apk_signature_cert_subject), certDetails.subjectDn)
                    DetailRow(stringResource(Res.string.apk_signature_cert_issuer), certDetails.issuerDn)
                    DetailRow(stringResource(Res.string.apk_signature_cert_sha256), certDetails.sha256Fingerprint)
                    DetailRow(stringResource(Res.string.apk_signature_cert_valid_from), certDetails.notBefore)
                    DetailRow(stringResource(Res.string.apk_signature_cert_valid_until), certDetails.notAfter)
                }
                key.locked -> {
                    BasicText(
                        text = stringResource(Res.string.keystore_cert_hint_locked),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    )
                }
                else -> {
                    BasicText(
                        text = stringResource(Res.string.keystore_cert_none),
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    )
                }
            }
        }
    }
}

/** 编辑已导入签名数据的名称、别名、密码与证书路径；密码留空表示不修改。 */
@Composable
internal fun KeystoreEditDialog(
    key: KeystoreInfo,
    onConfirm: (KeystoreInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(key.name) }
    var alias by remember { mutableStateOf(key.alias) }
    var storePassword by remember { mutableStateOf("") }
    var keyPassword by remember { mutableStateOf("") }
    var certificatePath by remember { mutableStateOf(key.certificatePath.orEmpty()) }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.keystore_edit_title)) },
        buttons = {
            DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = stringResource(Res.string.keystore_edit),
                enabled = name.isNotBlank() && alias.isNotBlank(),
                onClick = {
                    onConfirm(
                        key.copy(
                            name = name.trim(),
                            alias = alias.trim(),
                            storePassword = storePassword.ifBlank { key.storePassword },
                            keyPassword = keyPassword.ifBlank { key.keyPassword },
                            certificatePath = certificatePath.trim().takeIf { it.isNotBlank() },
                            locked = key.locked && storePassword.isBlank() && keyPassword.isBlank(),
                        )
                    )
                },
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogInputField(value = name, onValueChange = { name = it }, label = stringResource(Res.string.keystore_name))
            DialogInputField(value = alias, onValueChange = { alias = it }, label = stringResource(Res.string.keystore_alias))
            DialogInputField(
                value = storePassword,
                onValueChange = { storePassword = it },
                label = "${stringResource(Res.string.keystore_store_password)}（${stringResource(Res.string.keystore_password_keep_hint)}）",
                visualTransformation = PasswordVisualTransformation(),
            )
            DialogInputField(
                value = keyPassword,
                onValueChange = { keyPassword = it },
                label = "${stringResource(Res.string.keystore_key_password)}（${stringResource(Res.string.keystore_password_keep_hint)}）",
                visualTransformation = PasswordVisualTransformation(),
            )
            if (key.type == KeystoreType.PK8_PEM) {
                DialogInputField(
                    value = certificatePath,
                    onValueChange = { certificatePath = it },
                    label = stringResource(Res.string.keystore_cert_path),
                )
            }
        }
    }
}
