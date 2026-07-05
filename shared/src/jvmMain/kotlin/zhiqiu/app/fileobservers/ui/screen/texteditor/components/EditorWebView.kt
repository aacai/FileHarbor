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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

private val json = Json { ignoreUnknownKeys = true }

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

    var translateSelectedText by remember { mutableStateOf<String?>(null) }
    var translatedResult by remember { mutableStateOf<String?>(null) }
    var isTranslating by remember { mutableStateOf(false) }
    var translateError by remember { mutableStateOf<String?>(null) }
    var translateSourceLang by remember { mutableStateOf("") }
    var translateTargetLang by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val settingsRepository = LocalSettingsRepository.current
    suspend fun translateText(text: String, from: String, to: String) =
        TranslateUtils.translate(text, from, to, settingsRepository.translateProviderFirst)

    LaunchedEffect(Unit) {
        viewModel.copyToClipboard = { text ->
            val clipboard = java.awt.Toolkit.getDefaultToolkit().systemClipboard
            val selection = java.awt.datatransfer.StringSelection(text)
            clipboard.setContents(selection, selection)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.translateRequest.collect { text ->
            translateSelectedText = text
            translatedResult = null
            translateError = null
            val detected = detectSourceLang(text)
            val sourceLang = detected
            val targetLang = autoTargetLang(detected)
            translateSourceLang = sourceLang
            translateTargetLang = targetLang
            isTranslating = true
            translateText(text, sourceLang, targetLang)
                .onSuccess { result -> translatedResult = result }
                .onFailure { e -> translateError = e.message ?: "Unknown error" }
            isTranslating = false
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

        translateSelectedText?.let { selectedText ->
            TranslateResultDialog(
                sourceText = selectedText,
                translatedResult = translatedResult,
                isTranslating = isTranslating,
                error = translateError,
                sourceLang = translateSourceLang,
                targetLang = translateTargetLang,
                onSourceLangChange = { lang ->
                    translateSourceLang = lang
                    scope.launch { settingsRepository.setTranslateSourceLang(lang) }
                    translatedResult = null
                    translateError = null
                    isTranslating = true
                    scope.launch {
                        translateText(translateSelectedText ?: "", lang, translateTargetLang)
                            .onSuccess { translatedResult = it }
                            .onFailure { translateError = it.message ?: "Unknown error" }
                        isTranslating = false
                    }
                },
                onTargetLangChange = { lang ->
                    translateTargetLang = lang
                    scope.launch { settingsRepository.setTranslateTargetLang(lang) }
                    translatedResult = null
                    translateError = null
                    isTranslating = true
                    scope.launch {
                        translateText(translateSelectedText ?: "", translateSourceLang, lang)
                            .onSuccess { translatedResult = it }
                            .onFailure { translateError = it.message ?: "Unknown error" }
                        isTranslating = false
                    }
                },
                onSwapLangs = {
                    val temp = translateSourceLang
                    translateSourceLang = translateTargetLang
                    translateTargetLang = temp
                    scope.launch {
                        settingsRepository.setTranslateSourceLang(translateSourceLang)
                        settingsRepository.setTranslateTargetLang(translateTargetLang)
                    }
                    translatedResult = null
                    translateError = null
                    isTranslating = true
                    scope.launch {
                        translateText(translateSelectedText ?: "", translateSourceLang, translateTargetLang)
                            .onSuccess { translatedResult = it }
                            .onFailure { translateError = it.message ?: "Unknown error" }
                        isTranslating = false
                    }
                },
                onSplitText = { splitText ->
                    translateSelectedText = splitText
                    translatedResult = null
                    translateError = null
                    isTranslating = true
                    scope.launch {
                        translateText(splitText, translateSourceLang, translateTargetLang)
                            .onSuccess { translatedResult = it }
                            .onFailure { translateError = it.message ?: "Unknown error" }
                        isTranslating = false
                    }
                },
                onDismiss = {
                    translateSelectedText = null
                    translatedResult = null
                    translateError = null
                    isTranslating = false
                }
            )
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
                runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull()
            }
            viewModel.bridge.onHistoryChanged(
                p?.get("canUndo")?.jsonPrimitive?.boolean ?: false,
                p?.get("canRedo")?.jsonPrimitive?.boolean ?: false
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
                runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull()
            }
            viewModel.bridge.onCursorInfo(
                p?.get("line")?.jsonPrimitive?.int ?: 0,
                p?.get("column")?.jsonPrimitive?.int ?: 0,
                p?.get("lineCount")?.jsonPrimitive?.int ?: 0,
                p?.get("charCount")?.jsonPrimitive?.int ?: 0,
                p?.get("languageName")?.jsonPrimitive?.content ?: ""
            )
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onSelectionChanged"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull()
            }
            viewModel.bridge.onSelectionChanged(
                p?.get("hasSelection")?.jsonPrimitive?.boolean ?: false,
                p?.get("selectedText")?.jsonPrimitive?.content ?: "",
                p?.get("startLine")?.jsonPrimitive?.int ?: 0,
                p?.get("startColumn")?.jsonPrimitive?.int ?: 0,
                p?.get("endLine")?.jsonPrimitive?.int ?: 0,
                p?.get("endColumn")?.jsonPrimitive?.int ?: 0
            )
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onSearchResult"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull()
            }
            viewModel.bridge.onSearchResult(
                p?.get("count")?.jsonPrimitive?.int ?: 0,
                p?.get("currentIndex")?.jsonPrimitive?.int ?: 0
            )
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onTranslateRequest"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull()
            }
            viewModel.bridge.onTranslateRequest(p?.get("selectedText")?.jsonPrimitive?.content ?: "")
            callback("")
        }
    })
    jsBridge.register(object : IJsMessageHandler {
        override fun methodName(): String = "onCopyRequest"
        override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
            val p = message.params.takeIf { it.isNotBlank() }?.let {
                runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull()
            }
            val text = p?.get("selectedText")?.jsonPrimitive?.content ?: ""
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
