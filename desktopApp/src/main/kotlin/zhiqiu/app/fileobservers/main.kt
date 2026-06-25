package zhiqiu.app.fileobservers

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.multiplatform.webview.util.addTempDirectoryRemovalHook
import dev.datlag.kcef.KCEF
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import zhiqiu.app.fileobservers.core.util.AppLogger

fun main() {
    Runtime.getRuntime().addShutdownHook(Thread { AppLogger.flush() })

    val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        defaultHandler?.uncaughtException(thread, throwable)
    }

    applicationMain()
}

private fun applicationMain() = application {
    addTempDirectoryRemovalHook()

    var kcefInitialized by remember { mutableStateOf(false) }
    var kcefError by remember { mutableStateOf<String?>(null) }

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
                it.printStackTrace()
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
    ) {
        when {
            kcefError != null -> {
                androidx.compose.material3.Text("WebView 初始化失败: $kcefError")
            }
            !kcefInitialized -> {
                androidx.compose.material3.Text("正在初始化 WebView...")
            }
            else -> App()
        }
    }
}