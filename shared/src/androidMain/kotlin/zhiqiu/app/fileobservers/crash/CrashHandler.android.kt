package zhiqiu.app.fileobservers.crash

actual fun installCrashHandler() {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        CrashReport.record(thread, throwable)
        previous?.uncaughtException(thread, throwable)
    }
}
