package zhiqiu.app.fileobservers.core.util

import co.touchlab.kermit.Logger
import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import co.touchlab.kermit.StaticConfig

class ConsoleLogWriter : LogWriter() {
    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        println("[$severity][$tag] $message")
    }
}

object AppLogger {
    private val fileLogWriter: FileLogWriter = FileLogWriter()

    val logger: Logger = Logger(
        StaticConfig(
            logWriterList = listOf(
                ConsoleLogWriter(),
                fileLogWriter
            ),
            minSeverity = Severity.Verbose
        )
    )

    fun logFilePath(): String = fileLogWriter.filePath

    fun flush() = fileLogWriter.flush()
}
