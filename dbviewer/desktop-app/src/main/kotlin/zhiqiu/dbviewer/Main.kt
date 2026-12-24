package zhiqiu.dbviewer

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.dp
import zhiqiu.applewidgets.kmp.oink.theme.OinkAccent
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

private val initialWidth = 1180.dp
private val initialHeight = 760.dp

fun main() = application {
    val lifecycle = androidx.compose.runtime.remember { WorkbenchWindow() }
    Window(onCloseRequest = { lifecycle.close(::exitApplication) }, title = lifecycle.title,
        state = rememberWindowState(width = initialWidth, height = initialHeight)) {
        OinkTheme(accent = OinkAccent.Blue) {
            DatabaseWorkbench(connect = ::LocalMySql, postgres = ::LocalPostgres, credentials = localCredentials, window = lifecycle)
        }
    }
}
