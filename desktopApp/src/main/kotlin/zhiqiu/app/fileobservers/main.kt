package zhiqiu.app.fileobservers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import zhiqiu.app.fileobservers.core.util.AppLogger
import zhiqiu.app.fileobservers.webview.KcefState
import java.io.File

fun main() {
    Runtime.getRuntime().addShutdownHook(Thread { AppLogger.flush() })

    val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        defaultHandler?.uncaughtException(thread, throwable)
    }

    applicationMain()
}

private fun applicationMain() = application {
    var appReady by remember { mutableStateOf(false) }
    var kcefFailed by remember { mutableStateOf(false) }

    if (!appReady) {
        KcefInitWindow(
            onInitialized = { appReady = true },
            onFailed = {
                kcefFailed = true
                appReady = true
            },
            onExitRequest = ::exitApplication
        )
        return@application
    }

    Window(
        onCloseRequest = {
            AppLogger.flush()
            exitApplication()
        },
        title = if (kcefFailed) "FileObersersKm (WebView Fallback)" else "FileObersersKm",
    ) {
        App()
    }
}

@Composable
private fun KcefInitWindow(
    onInitialized: () -> Unit,
    onFailed: () -> Unit,
    onExitRequest: () -> Unit
) {
    var downloading by remember { mutableStateOf(0f) }
    var statusText by remember { mutableStateOf("Preparing WebView (KCEF)...") }
    var initFailed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val installDir = File("jcef-bundle").absoluteFile
            fixKcefBundleStructure(installDir)

            val kcefBuilder = dev.datlag.kcef.KCEFBuilder().apply {
                installDir(installDir)
                progress {
                    onDownloading { progress ->
                        downloading = progress
                        statusText = "Downloading WebView components... ${(progress * 100).toInt()}%"
                    }
                    onExtracting {
                        statusText = "Extracting WebView components..."
                    }
                    onInitializing {
                        statusText = "Initializing WebView..."
                    }
                    onInitialized {
                        statusText = "WebView ready!"
                    }
                }
                download {
                    github()
                }
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                dev.datlag.kcef.KCEF.init(kcefBuilder)
            }
            KcefState.onInitialized()
            onInitialized()
        } catch (e: Exception) {
            initFailed = true
            KcefState.onFailed()
            statusText = "KCEF init failed: ${e.message}"
        }
    }

    Window(
        onCloseRequest = onExitRequest,
        title = "FileObersersKm - KCEF Setup"
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (!initFailed) {
                    if (downloading > 0f) {
                        LinearProgressIndicator(
                            progress = { downloading },
                            modifier = Modifier.fillMaxWidth(0.5f)
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Editor WebView will not be available. Text editor feature may be disabled.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onFailed) {
                        Text("Continue without WebView")
                    }
                }
            }
        }
    }
}

/**
 * 修正 macOS 上 KCEF 解压后的 bundle 目录结构。
 * KCEF 期望 Chromium Embedded Framework.framework 直接位于 <installDir>/Frameworks/ 下，
 * 但实际解压后嵌套在 cef_server.app/Contents/Frameworks/ 里，导致 dlopen 失败。
 */
private fun fixKcefBundleStructure(installDir: File) {
    if (!System.getProperty("os.name").lowercase().contains("mac")) return

    val frameworksDir = File(installDir, "Frameworks")
    val targetFramework = File(frameworksDir, "Chromium Embedded Framework.framework")
    if (targetFramework.exists()) return

    val sourceFramework = File(
        frameworksDir,
        "cef_server.app/Contents/Frameworks/Chromium Embedded Framework.framework"
    )
    if (!sourceFramework.exists()) return

    sourceFramework.copyRecursively(targetFramework, overwrite = true)
}
