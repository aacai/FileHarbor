package zhiqiu.app.fileobservers.core.util

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import java.io.File
import zhiqiu.app.fileobservers.getHomeDir

class FileLogWriter : LogWriter() {

    private val logFile: File by lazy {
        val dir = File(getHomeDir(), ".fileobservers")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "app.log")
        if (file.length() > 5 * 1024 * 1024) {
            file.writeText("")
        }
        file
    }

    val filePath: String get() = logFile.absolutePath

    private val buffer = StringBuilder()

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val line = buildString {
            append("[${severity.name}][$tag] $message")
            if (throwable != null) {
                append("\n${throwable.stackTraceToString()}")
            }
        }
        synchronized(this) {
            buffer.appendLine(line)
        }
    }

    fun flush() {
        synchronized(this) {
            if (buffer.isNotEmpty()) {
                try {
                    logFile.appendText(buffer.toString())
                    buffer.clear()
                } catch (_: Exception) {
                }
            }
        }
    }
}
