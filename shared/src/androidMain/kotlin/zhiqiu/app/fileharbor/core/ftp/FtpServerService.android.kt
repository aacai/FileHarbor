package zhiqiu.app.fileharbor.core.ftp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import zhiqiu.app.fileharbor.core.webdav.WebDavShareServer
import zhiqiu.app.fileharbor.data.FtpMountRepository
import zhiqiu.app.fileharbor.getApplicationContext

class FtpServerService : Service() {

    companion object {
        private const val TAG = "FtpServerService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "ftp_server_channel"
        private const val WAKELOCK_TAG = "fileharbor:share_server"
        private const val MAX_START_RETRIES = 5
        private const val NETWORK_RESTART_DEBOUNCE_MS = 1500L

        fun start(context: Context) {
            val intent = Intent(context, FtpServerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FtpServerService::class.java)
            context.stopService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val handler = Handler(Looper.getMainLooper())

    private var wakeLock: PowerManager.WakeLock? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var skipInitialNetworkEvent = true
    private var lastNetworkRestartAt = 0L
    private var retryCount = 0
    private var retryRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val foregroundStarted = runCatching {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                createNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        }.isSuccess
        if (!foregroundStarted) {
            stopSelf()
            return
        }

        acquireWakeLock()
        ensureWebDavRepository()
        registerNetworkCallback()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startServers()
        return START_STICKY
    }

    override fun onDestroy() {
        cancelRetry()
        unregisterNetworkCallback()
        serviceScope.cancel()
        releaseWakeLock()

        if (FtpServerManager.instance.state.value == FtpServerManager.ServerState.RUNNING) {
            FtpServerManager.instance.stop()
        }
        WebDavShareServer.stop()
        super.onDestroy()
    }

    private fun ensureWebDavRepository() {
        if (WebDavShareServer.hasRepository()) return
        serviceScope.launch {
            runCatching {
                val repository = FtpMountRepository()
                repository.load()
                WebDavShareServer.setRepository(repository)
            }
        }
    }

    private fun startServers() {
        cancelRetry()

        var allStarted = true
        runCatching { WebDavShareServer.ensureStarted() }
            .onFailure { allStarted = false }
        if (WebDavShareServer.state.value == WebDavShareServer.ServerState.ERROR) {
            allStarted = false
        }

        val ftpStarted = runCatching { FtpServerManager.instance.ensureStarted() }
            .getOrDefault(false)
        if (!ftpStarted) allStarted = false

        if (!allStarted && retryCount < MAX_START_RETRIES) {
            retryCount++
            retryRunnable = Runnable { startServers() }.also {
                handler.postDelayed(it, 1500L * retryCount)
            }
        } else {
            retryCount = 0
        }
    }

    private fun restartServers() {
        cancelRetry()
        runCatching { FtpServerManager.instance.restart() }
        runCatching { WebDavShareServer.restart() }
        retryCount = 0
    }

    private fun cancelRetry() {
        retryRunnable?.let { handler.removeCallbacks(it) }
        retryRunnable = null
    }

    private fun registerNetworkCallback() {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onNetworkChanged()
            }

            override fun onLinkPropertiesChanged(
                network: Network,
                linkProperties: LinkProperties,
            ) {
                onNetworkChanged()
            }
        }
        runCatching { manager.registerDefaultNetworkCallback(callback) }
        networkCallback = callback
    }

    private fun unregisterNetworkCallback() {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return
        networkCallback?.let { callback ->
            runCatching { manager.unregisterNetworkCallback(callback) }
        }
        networkCallback = null
    }

    private fun onNetworkChanged() {
        if (skipInitialNetworkEvent) {
            skipInitialNetworkEvent = false
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastNetworkRestartAt < NETWORK_RESTART_DEBOUNCE_MS) return
        lastNetworkRestartAt = now
        handler.post { restartServers() }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "文件共享服务",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "FTP / WebDAV 局域网共享服务"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val tapIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = tapIntent?.let {
            PendingIntent.getActivity(
                this,
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val stopIntent = Intent(this, FtpServerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("文件共享服务运行中")
            .setContentText("FTP / WebDAV 局域网共享")
            .setSmallIcon(android.R.drawable.ic_menu_share)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "停止", stopPendingIntent)

        return builder.build()
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKELOCK_TAG
        ).apply {
            setReferenceCounted(false)
            // 不设固定超时，避免黑屏超过 24h 后锁自动释放导致 socket 停滞；onDestroy 必然释放。
            acquire()
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
        wakeLock = null
    }
}

private const val ACTION_STOP = "STOP_FTP_SERVER"

actual fun startFtpForegroundService() {
    val context = getApplicationContext() ?: return
    FtpServerService.start(context)
}

actual fun stopFtpForegroundService() {
    val context = getApplicationContext() ?: return
    FtpServerService.stop(context)
}

actual fun isBatteryOptimizationExempted(): Boolean {
    val context = getApplicationContext() ?: return true
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        ?: return true
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

actual fun requestBatteryOptimizationExemption() {
    val context = getApplicationContext() ?: return
    if (isBatteryOptimizationExempted()) return

    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

actual fun requestNotificationPermission() {
    val context = getApplicationContext() ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
