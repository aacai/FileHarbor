package zhiqiu.app.fileobservers.ui.component
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import zhiqiu.app.fileobservers.ui.m3.Button
import zhiqiu.app.fileobservers.ui.m3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.storage_access_all_files
import fileobserverskm.shared.generated.resources.storage_access_body
import fileobserverskm.shared.generated.resources.storage_access_choose_folder
import fileobserverskm.shared.generated.resources.storage_access_title
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.saf.hasSafTreeAccess
import zhiqiu.app.fileobservers.core.saf.persistSafTreeUri
import zhiqiu.app.fileobservers.hasStoragePermission

@Composable
actual fun StorageAccessGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(hasStoragePermission() || hasSafTreeAccess())
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = hasStoragePermission() || hasSafTreeAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val treeLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            if (uri != null) {
                persistSafTreeUri(context, uri)
                granted = true
            }
        }

    if (granted) {
        content()
        return
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = stringResource(Res.string.storage_access_title),
            style = OinkTheme.textStyles.h4.copy(color = OinkTheme.colors.text)
        )
        Spacer(modifier = Modifier.height(16.dp))
        BasicText(
            text = stringResource(Res.string.storage_access_body),
            style = OinkTheme.textStyles.bodyLarge.copy(color = OinkTheme.colors.text2)
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = { treeLauncher.launch(null) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            BasicText(
                text = stringResource(Res.string.storage_access_choose_folder),
                style = OinkTheme.textStyles.body
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val intent =
                        Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    context.startActivity(intent)
                } else {
                    // 旧版走读写权限时仍由系统弹窗；此处引导到应用详情作兜底
                    val intent =
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    context.startActivity(intent)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            BasicText(
                text = stringResource(Res.string.storage_access_all_files),
                style = OinkTheme.textStyles.body
            )
        }
    }
}
