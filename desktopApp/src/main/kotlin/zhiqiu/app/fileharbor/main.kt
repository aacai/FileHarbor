package zhiqiu.app.fileharbor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import zhiqiu.app.fileharbor.ui.m3.MaterialTheme
import zhiqiu.app.fileharbor.ui.m3.Surface
import zhiqiu.app.fileharbor.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import zhiqiu.app.fileharbor.core.util.AppLogger
import zhiqiu.app.fileharbor.ui.theme.installMacCustomTitleBar
import zhiqiu.app.fileharbor.ui.theme.installWindowsTitleBar

private val globalError = mutableStateOf<String?>(null)

fun main() {
    // macOS：在创建窗口前设置原生窗口外观为“跟随系统”，
    // 使主窗口标题栏（顶栏）随 macOS 深浅色模式实时切换。
    // 应用内显式选择 DARK/LIGHT 时，会由 ApplySystemBarStyle 反射覆盖到具体外观。
    if (System.getProperty("os.name").lowercase().contains("mac")) {
        System.setProperty("apple.awt.application.appearance", "system")
    }

    // macOS 上独立窗口弹窗短暂置顶拉到前台
    fixDialogWindowsOnMac()

    Runtime.getRuntime().addShutdownHook(Thread { AppLogger.flush() })

    val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val trace = sw.toString()
        System.err.println("[UncaughtException] Thread=${thread.name}\n$trace")
        File("crash.log").writeText("[${java.time.LocalDateTime.now()}] Thread=${thread.name}\n$trace")
        globalError.value = trace
        defaultHandler?.uncaughtException(thread, throwable)
    }

    applicationMain()
}

private fun fixDialogWindowsOnMac() {
    if (!System.getProperty("os.name").lowercase().contains("mac")) return

    java.awt.Toolkit.getDefaultToolkit().addAWTEventListener({ event ->
        if (event !is java.awt.event.WindowEvent) return@addAWTEventListener
        if (event.id != java.awt.event.WindowEvent.WINDOW_OPENED) return@addAWTEventListener
        val w = event.window
        // 跳过主窗口（JFrame），只处理 Dialog/Popup 窗口
        if (w is java.awt.Frame) return@addAWTEventListener

        javax.swing.SwingUtilities.invokeLater {
            w.isAlwaysOnTop = true
            javax.swing.Timer(500) { w.isAlwaysOnTop = false }.start()
        }
    }, java.awt.AWTEvent.WINDOW_EVENT_MASK)
}

private fun applicationMain() = application {
    val databaseWindow = androidx.compose.runtime.remember { zhiqiu.dbviewer.WorkbenchWindow() }
    Window(
        onCloseRequest = {
            databaseWindow.close {
                AppLogger.flush()
                exitApplication()
            }
        },
        title = "FileHarbor",
        state = WindowState(width = 1280.dp, height = 800.dp),
    ) {
        // macOS：内容延伸进标题栏 + 标题栏透明，颜色等于 App 背景色，并保留原生红绿灯。
        // Windows：保留原生标题栏，但用 DWM 把底色/文字色改成与 App 主题一致。
        LaunchedEffect(window) {
            installMacCustomTitleBar(window)
            installWindowsTitleBar(window)
        }
        Surface(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            val fatalError by globalError
            if (fatalError != null) {
                ErrorScreen(fatalError!!)
            } else {
                App(databasePage = { exit ->
                    zhiqiu.dbviewer.DatabaseWorkbench(
                        window = databaseWindow,
                        credentials = zhiqiu.dbviewer.localCredentials,
                        postgres = { port, user, password -> zhiqiu.dbviewer.LocalPostgres(port, user, password) },
                        connect = { port, user, password -> zhiqiu.dbviewer.LocalMySql(port, user, password) },
                        onExit = exit,
                        compact = zhiqiu.app.fileharbor.ui.util.rememberWindowSizeClass() ==
                            zhiqiu.app.fileharbor.ui.util.WindowSizeClass.COMPACT,
                    )
                })
            }
        }
    }
}

@Composable
private fun ErrorScreen(error: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Crash",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = error,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(8.dp)
        )
    }
}
