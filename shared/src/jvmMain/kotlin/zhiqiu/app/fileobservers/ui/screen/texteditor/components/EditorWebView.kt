package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.multiplatform.webview.jsbridge.IJsMessageHandler
import com.multiplatform.webview.jsbridge.JsMessage
import com.multiplatform.webview.jsbridge.WebViewJsBridge
import com.multiplatform.webview.jsbridge.rememberWebViewJsBridge
import com.multiplatform.webview.web.LoadingState
import com.multiplatform.webview.web.WebView
import com.multiplatform.webview.web.WebViewNavigator
import com.multiplatform.webview.web.rememberWebViewNavigator
import com.multiplatform.webview.web.rememberWebViewState
import com.multiplatform.webview.web.NativeWebView
import kotlinx.coroutines.delay
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

private val gson = Gson()

/**
 * 将 jar 内的 editor 资源解压到临时目录，返回 file:// URL。
 * KCEF(Chromium) 无法加载 jar: 协议的资源，必须使用文件系统路径。
 */
private fun resolveEditorUrl(): String {
    return runCatching {
        val indexUrl = Thread.currentThread().contextClassLoader
            ?.getResource("editor/index.html")
            ?: return ""
        val jarFile = runCatching {
            java.net.URI(indexUrl.toString()).let {
                val path = it.path ?: it.rawSchemeSpecificPart
                if (path.startsWith("file:")) path.substringAfter("file:") else path
            }.let { java.io.File(it) }
        }.getOrNull()

        val targetDir = java.io.File(System.getProperty("java.io.tmpdir"), "fileobservers-editor")
        if (!targetDir.exists()) targetDir.mkdirs()

        // 如果是 jar 内资源，解压整个 editor 目录
        if (indexUrl.toString().startsWith("jar:")) {
            val jarPath = indexUrl.toString()
                .removePrefix("jar:file:")
                .substringBefore("!/")
            java.util.jar.JarFile(jarPath).use { jar ->
                val entries = jar.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.name.startsWith("editor/")) {
                        val outFile = java.io.File(targetDir, entry.name.removePrefix("editor/"))
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            jar.getInputStream(entry).use { input ->
                                outFile.outputStream().use { output -> input.copyTo(output) }
                            }
                        }
                    }
                }
            }
            java.io.File(targetDir, "index.html").toURI().toString()
        } else {
            // 开发环境（非 jar），直接使用文件路径
            java.io.File(indexUrl.toURI()).toURI().toString()
        }
    }.getOrDefault("")
}

@Composable
actual fun EditorWebView(
    viewModel: TextEditorViewModel,
    modifier: Modifier
) {
    val state by viewModel.state.collectAsState()
    var showLoading by remember { mutableStateOf(true) }

    val editorUrl = remember { resolveEditorUrl() }

    val webViewState = rememberWebViewState(
        url = editorUrl.ifEmpty { "about:blank" }
    ).also {
        it.webSettings.isJavaScriptEnabled = true
    }

    val navigator = rememberWebViewNavigator()
    val jsBridge = rememberWebViewJsBridge(navigator)

    LaunchedEffect(Unit) {
        viewModel.copyToClipboard = { text ->
            val clipboard = java.awt.Toolkit.getDefaultToolkit().systemClipboard
            val selection = java.awt.datatransfer.StringSelection(text)
            clipboard.setContents(selection, selection)
        }
    }

    viewModel.jsExecutor = { js ->
        navigator.evaluateJavaScript(js)
    }
    viewModel.jsEvaluator = { js, callback ->
        navigator.evaluateJavaScript(js) { result -> callback(result) }
    }

    LaunchedEffect(state.isContentPushed) {
        if (state.isContentPushed) {
            kotlinx.coroutines.delay(200)
            showLoading = false
        }
    }

    LaunchedEffect(jsBridge) {
        registerEditorHandlers(jsBridge, viewModel)
    }

    LaunchedEffect(webViewState.loadingState) {
        if (webViewState.loadingState is LoadingState.Finished) {
            navigator.evaluateJavaScript("editorSetTheme(${state.isDarkTheme})")
        }
    }

    LaunchedEffect(state.isDarkTheme) {
        if (!showLoading) {
            navigator.evaluateJavaScript("editorSetTheme(${state.isDarkTheme})")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onWebViewReady()
        delay(1500)
        if (!viewModel.state.value.isEditorReady) {
            viewModel.bridge.onEditorReady()
        }
    }

    Box(modifier = modifier) {
        WebView(
            state = webViewState,
            modifier = Modifier.fillMaxSize(),
            navigator = navigator,
            webViewJsBridge = jsBridge,
            captureBackPresses = false,
            onCreated = { _: NativeWebView -> },
            onDispose = { _: NativeWebView -> }
        )

        if (showLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
    }
}

private fun registerEditorHandlers(
    jsBridge: WebViewJsBridge,
    viewModel: TextEditorViewModel
) {
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onEditorReady"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            viewModel.bridge.onEditorReady()
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onContentChanged"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            viewModel.bridge.onContentChanged()
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onContentReverted"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            viewModel.bridge.onContentReverted()
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onHistoryChanged"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { gson.fromJson(it, JsonObject::class.java) }.getOrNull()
            }
            viewModel.bridge.onHistoryChanged(
                p?.get("canUndo")?.asBoolean ?: false,
                p?.get("canRedo")?.asBoolean ?: false
            )
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onSaveRequest"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            viewModel.bridge.onSaveRequest()
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onCursorInfo"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { gson.fromJson(it, JsonObject::class.java) }.getOrNull()
            }
            viewModel.bridge.onCursorInfo(
                p?.get("line")?.asInt ?: 0,
                p?.get("column")?.asInt ?: 0,
                p?.get("lineCount")?.asInt ?: 0,
                p?.get("charCount")?.asInt ?: 0,
                p?.get("languageName")?.asString ?: ""
            )
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onSearchResult"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { gson.fromJson(it, JsonObject::class.java) }.getOrNull()
            }
            viewModel.bridge.onSearchResult(
                p?.get("count")?.asInt ?: 0,
                p?.get("currentIndex")?.asInt ?: 0
            )
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onTranslateRequest"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { gson.fromJson(it, JsonObject::class.java) }.getOrNull()
            }
            viewModel.bridge.onTranslateRequest(p?.get("selectedText")?.asString ?: "")
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onCopyRequest"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { gson.fromJson(it, JsonObject::class.java) }.getOrNull()
            }
            val text = p?.get("selectedText")?.asString ?: ""
            if (text.isNotBlank()) {
                val clipboard = java.awt.Toolkit.getDefaultToolkit().systemClipboard
                val selection = java.awt.datatransfer.StringSelection(text)
                clipboard.setContents(selection, selection)
            }
            viewModel.bridge.onCopyRequest(text)
            callback("")
        }
    })
}