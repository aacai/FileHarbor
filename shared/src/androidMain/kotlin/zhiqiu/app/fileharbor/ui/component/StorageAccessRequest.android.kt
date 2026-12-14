package zhiqiu.app.fileharbor.ui.component

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import zhiqiu.app.fileharbor.getApplicationContext

actual fun openSystemStorageAccessSettings() {
    val context = getApplicationContext() ?: return
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
