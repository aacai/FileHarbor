package zhiqiu.app.fileobservers

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import zhiqiu.app.fileobservers.core.util.AppLogger

fun main() = application {
    Runtime.getRuntime().addShutdownHook(Thread { AppLogger.flush() })
    Window(
        onCloseRequest = {
            AppLogger.flush()
            exitApplication()
        },
        title = "FileObersersKm",
    ) {
        App()
    }
}