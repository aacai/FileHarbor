package zhiqiu.app.fileobservers.core.ftp

expect fun startFtpForegroundService()

expect fun stopFtpForegroundService()

expect fun isBatteryOptimizationExempted(): Boolean

expect fun requestBatteryOptimizationExemption()

expect fun requestNotificationPermission()
