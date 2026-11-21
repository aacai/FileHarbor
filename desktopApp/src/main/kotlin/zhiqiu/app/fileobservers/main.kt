package zhiqiu.app.fileobservers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Surface
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import com.multiplatform.webview.util.addTempDirectoryRemovalHook
import dev.datlag.kcef.KCEF
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.kcef_init_downloading
import fileobserverskm.shared.generated.resources.kcef_init_error_title
import fileobserverskm.shared.generated.resources.kcef_init_error_unknown
import fileobserverskm.shared.generated.resources.kcef_init_prepare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.ui.theme.installMacCustomTitleBar

private val globalError = mutableStateOf<String?>(null)

fun main() {
    // Dialog/Popup 走独立窗口，不被 KCEF WebView 原生层挡住
    // https://kotlinlang.org/docs/multiplatform/compose-desktop-swing-interoperability.html
    // System.setProperty("compose.layers.type", "WINDOW")

    // macOS：在创建窗口前设置原生窗口外观为“跟随系统”，
    // 使主窗口标题栏（顶栏）随 macOS 深浅色模式实时切换。
    // 应用内显式选择 DARK/LIGHT 时，会由 ApplySystemBarStyle 反射覆盖到具体外观。
    if (System.getProperty("os.name").lowercase().contains("mac")) {
        System.setProperty("apple.awt.application.appearance", "system")
    }

    // macOS 上独立窗口弹窗可能被 KCEF 挡住，短暂置顶拉到前台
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
    addTempDirectoryRemovalHook()

    var kcefInitialized by remember { mutableStateOf(false) }
    var kcefError by remember { mutableStateOf<String?>(null) }
    var kcefProgress by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                KCEF.init(
                    builder = {
                        installDir(File("kcef-bundle"))
                        progress {
                            onInitialized {
                                kcefInitialized = true
                            }
                            onDownloading {
                                kcefProgress = it / 100f
                            }
                        }
                        download {
                            github {
                                release("jbr-release-17.0.12b1207.37")
                            }
                        }
                        settings {
                            cachePath = File("cache").absolutePath
                        }
                    },
                    onError = {
                        kcefError = it?.message ?: "KCEF init failed"
                        it?.printStackTrace()
                    },
                    onRestartRequired = {
                        println("[KCEF] Restart required")
                    }
                )
            }.onFailure {
                kcefError = it.message ?: "KCEF init failed"
                it?.printStackTrace()
            }
        }
    }

    Window(
        onCloseRequest = {
            AppLogger.flush()
            KCEF.disposeBlocking()
            exitApplication()
        },
        title = "FileObersersKm",
        state = WindowState(width = 1280.dp, height = 800.dp),
    ) {
        // macOS：内容延伸进标题栏 + 标题栏透明，颜色等于 App 背景色，并保留原生红绿灯。
        LaunchedEffect(window) {
            installMacCustomTitleBar(window)
        }
        Surface(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                kcefError != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.kcef_init_error_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = kcefError ?: stringResource(Res.string.kcef_init_error_unknown),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                !kcefInitialized -> {
                    val progress = kcefProgress.coerceIn(0f, 1f)
                    val percent = (progress * 100).toInt()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MacOSProgressBar(
                            progress = progress,
                            modifier = Modifier.width(280.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = if (progress > 0f) {
                                val downloadedMb = progress * 200f
                                stringResource(Res.string.kcef_init_downloading, downloadedMb, percent)
                            } else {
                                stringResource(Res.string.kcef_init_prepare)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    val fatalError by globalError
                    if (fatalError != null) {
                        ErrorScreen(fatalError!!)
                    } else {
                        App()
                    }
                }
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

@Composable
private fun MacOSProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 6.dp
) {
    val trackColor = Color(0xFFE5E5E5)
    val fillColor = Color(0xFF007AFF)

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(fillColor)
        )
    }
}
