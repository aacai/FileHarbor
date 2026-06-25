package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
import zhiqiu.app.fileobservers.webview.KcefState

private val gson = Gson()

@Composable
actual fun EditorWebView(
    viewModel: TextEditorViewModel,
    modifier: Modifier
) {
    val state by viewModel.state.collectAsState()
    var contentPushed by remember { mutableStateOf(false) }
    var pageLoaded by remember { mutableStateOf(false) }

    val editorUrl = remember {
        Thread.currentThread().contextClassLoader
            ?.getResource("editor/index.html")
            ?.toExternalForm()
            ?: ""
    }

    val webViewState = rememberWebViewState(
        url = editorUrl.ifEmpty { "about:blank" }
    ).also {
        it.webSettings.isJavaScriptEnabled = true
    }

    val navigator = rememberWebViewNavigator()
    val jsBridge = rememberWebViewJsBridge(navigator)

    viewModel.jsExecutor = { js ->
        navigator.evaluateJavaScript(js)
    }
    viewModel.jsEvaluator = { js, callback ->
        navigator.evaluateJavaScript(js) { result -> callback(result) }
    }

    LaunchedEffect(jsBridge) {
        registerEditorHandlers(jsBridge, viewModel)
    }

    LaunchedEffect(webViewState.loadingState) {
        if (webViewState.loadingState is LoadingState.Finished && !pageLoaded) {
            pageLoaded = true
        }
    }

    LaunchedEffect(pageLoaded) {
        if (pageLoaded && !state.isEditorReady) {
            viewModel.onWebViewReady()
        }
    }

    LaunchedEffect(state.isEditorReady, state.isLoading, state.filePath, state.fileName) {
        if (state.isEditorReady && !state.isLoading && !contentPushed &&
            (state.filePath.isNotBlank() || state.fileName.isNotBlank())
        ) {
            viewModel.pushContentToWebView()
            contentPushed = true
        }
    }

    if (KcefState.isFailed) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "WebView unavailable (KCEF init failed).",
                color = MaterialTheme.colorScheme.error
            )
        }
        return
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

        if (!pageLoaded) {
            Box(
                modifier = Modifier.fillMaxSize(),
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
}