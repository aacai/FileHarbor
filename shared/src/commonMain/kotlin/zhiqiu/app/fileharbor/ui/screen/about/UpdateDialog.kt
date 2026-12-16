package zhiqiu.app.fileharbor.ui.screen.about

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import fileharbor.shared.generated.resources.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.update.*
import zhiqiu.app.fileharbor.installApk
import zhiqiu.app.fileharbor.openFileWithSystem
import zhiqiu.app.fileharbor.ui.component.*
import zhiqiu.app.fileharbor.ui.m3.RadioButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@Composable
internal fun UpdateDialog(onDismiss: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    var check by remember { mutableStateOf<UpdateCheck?>(null) }
    var failed by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<ReleaseAsset?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(-1) }
    var downloaded by remember { mutableStateOf<String?>(null) }
    var openFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(attempt) {
        check = null
        failed = false
        try {
            check = checkAppUpdate()
            selected = (check as? UpdateCheck.Available)?.assets?.firstOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
    val available = check as? UpdateCheck.Available
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.update_check)) },
        scrollContent = true,
        buttons = {
            DialogTextButton(label = stringResource(Res.string.close), onClick = onDismiss)
            if (failed) {
                DialogPrimaryButton(label = stringResource(Res.string.update_retry), onClick = {
                    failed = false
                    attempt++
                })
            } else if (downloaded != null) {
                DialogPrimaryButton(label = stringResource(Res.string.update_open), onClick = {
                    val path = downloaded ?: return@DialogPrimaryButton
                    openFailed = if (path.endsWith(".apk", ignoreCase = true)) !installApk(path)
                        else !openFileWithSystem(path)
                })
            } else if (available != null && selected != null && !downloading) {
                DialogPrimaryButton(label = stringResource(Res.string.update_download), onClick = {
                    val asset = selected ?: return@DialogPrimaryButton
                    downloading = true
                    progress = -1
                    scope.launch {
                        try {
                            downloaded = downloadAppUpdate(asset) { bytes, total ->
                                val percent = if (total > 0) (bytes * 100 / total).toInt().coerceIn(0, 100) else -1
                                if (progress != percent) progress = percent
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            failed = true
                        } finally {
                            downloading = false
                        }
                    }
                })
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space2)) {
            val message = when {
                failed -> stringResource(Res.string.update_failed)
                downloaded != null -> stringResource(Res.string.update_downloaded)
                downloading -> stringResource(Res.string.update_downloading)
                check == null -> stringResource(Res.string.update_checking)
                check == UpdateCheck.NoRelease -> stringResource(Res.string.update_no_release)
                check == UpdateCheck.Current -> stringResource(Res.string.update_current)
                else -> stringResource(Res.string.update_available)
            }
            OinkText(text = message, style = OinkTheme.textStyles.body, color = OinkTheme.colors.text)
            if (downloading && progress >= 0) {
                OinkText(text = "$progress%", style = OinkTheme.textStyles.body, color = OinkTheme.colors.text2)
            }
            downloaded?.let {
                OinkText(text = stringResource(Res.string.update_saved, it), style = OinkTheme.textStyles.caption, color = OinkTheme.colors.text2)
            }
            if (openFailed) {
                OinkText(text = stringResource(Res.string.update_open_failed), style = OinkTheme.textStyles.body, color = OinkTheme.colors.text2)
            }
            if (available != null && !failed && !downloading && downloaded == null) {
                OinkText(text = available.release.tag_name, style = OinkTheme.textStyles.h4, color = OinkTheme.colors.text)
                available.release.body?.takeIf { it.isNotBlank() }?.take(4000)?.let {
                    OinkText(text = it, style = OinkTheme.textStyles.body, color = OinkTheme.colors.text2)
                }
                if (available.assets.isEmpty()) {
                    OinkText(text = stringResource(Res.string.update_no_package), style = OinkTheme.textStyles.body, color = OinkTheme.colors.text2)
                } else {
                    available.assets.forEach { asset ->
                        Row(
                            Modifier.fillMaxWidth().clickable { selected = asset },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected == asset, onClick = { selected = asset })
                            Spacer(Modifier.width(OinkMetrics.Space2))
                            OinkText(text = asset.name, style = OinkTheme.textStyles.body, color = OinkTheme.colors.text)
                        }
                    }
                    OinkText(text = stringResource(Res.string.update_verifying), style = OinkTheme.textStyles.caption, color = OinkTheme.colors.text2)
                }
            }
        }
    }
}
