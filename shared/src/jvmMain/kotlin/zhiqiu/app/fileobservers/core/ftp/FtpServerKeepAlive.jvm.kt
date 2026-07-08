package zhiqiu.app.fileobservers.core.ftp

actual fun startFtpForegroundService() {
    // JVM 平台不需要前台服务保活
}

actual fun stopFtpForegroundService() {
    // JVM 平台不需要前台服务保活
}

actual fun isBatteryOptimizationExempted(): Boolean = true

actual fun requestBatteryOptimizationExemption() {
    // JVM 平台不需要电池优化排除
}

actual fun requestNotificationPermission() {
}