package zhiqiu.app.fileharbor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import zhiqiu.app.fileharbor.core.ftp.FtpServerService

class BootStartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        runCatching { FtpServerService.start(context.applicationContext) }
    }
}
