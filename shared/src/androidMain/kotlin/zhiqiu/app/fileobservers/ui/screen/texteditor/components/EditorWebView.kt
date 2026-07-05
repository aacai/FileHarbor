package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.texteditor.EditorJsBridge
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

private val bridgeJson = Json { ignoreUnknownKeys = true }

private const val MENU_ID_TRANSLATE = 0xF001

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun EditorWebView(
    viewModel: TextEditorViewModel,
    modifier: Modifier
) {
    val state by viewModel.state.collectAsState()
    var showLoading by remember { mutableStateOf(true) }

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

    val isReadOnlyRef = remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val kmpJsBridge = remember(viewModel) { KmpJsBridge(viewModel.bridge) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    LaunchedEffect(webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        viewModel.jsExecutor = { js ->
            if (Looper.myLooper() == Looper.getMainLooper()) {
                wv.evaluateJavascript(js, null)
            } else {
                mainHandler.post { wv.evaluateJavascript(js, null) }
            }
        }
        viewModel.jsEvaluator = { js, callback ->
            if (Looper.myLooper() == Looper.getMainLooper()) {
                wv.evaluateJavascript(js) { result -> callback(result) }
            } else {
                mainHandler.post { wv.evaluateJavascript(js) { result -> callback(result) } }
            }
        }
    }

    LaunchedEffect(state.isContentPushed) {
        if (state.isContentPushed) {
            kotlinx.coroutines.delay(200)
            showLoading = false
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

    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        viewModel.copyToClipboard = { text ->
            clipboardManager.setText(AnnotatedString(text))
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                object : WebView(ctx) {
                    override fun requestFocus(direction: Int, previouslyFocusedRect: android.graphics.Rect?): Boolean {
                        return if (isReadOnlyRef.value) false else super.requestFocus(direction, previouslyFocusedRect)
                    }

                    override fun startActionMode(callback: ActionMode.Callback?): ActionMode {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.hideSoftInputFromWindow(windowToken, 0)
                        val wrappedCallback = object : ActionMode.Callback {
                            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                                imm.hideSoftInputFromWindow(windowToken, 0)
                                menu?.add(Menu.NONE, MENU_ID_TRANSLATE, Menu.NONE, "Translate")
                                return callback?.onCreateActionMode(mode, menu) ?: true
                            }

                            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                                return callback?.onPrepareActionMode(mode, menu) ?: false
                            }

                            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
                                when (item?.itemId) {
                                    MENU_ID_TRANSLATE -> {
                                        evaluateJavascript("(function(){var s=editor.getSelection();return s||''})()") { result ->
                                            val text = result?.trim()?.removeSurrounding("\"")
                                                ?.replace("\\n", "\n")
                                                ?.replace("\\t", "\t")
                                                ?.replace("\\r", "\r")
                                                ?.replace("\\\\", "\\")
                                            if (!text.isNullOrBlank()) {
                                                viewModel.bridge.onTranslateRequest(text)
                                            }
                                        }
                                        mode?.finish()
                                        return true
                                    }
                                    android.R.id.copy -> {
                                        evaluateJavascript("editorCopySelection()") { result ->
                                            val text = result?.trim()?.removeSurrounding("\"")
                                                ?.replace("\\n", "\n")
                                                ?.replace("\\t", "\t")
                                                ?.replace("\\r", "\r")
                                                ?.replace("\\\\", "\\")
                                            if (!text.isNullOrBlank()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("text", text))
                                            }
                                        }
                                        mode?.finish()
                                        return true
                                    }
                                    android.R.id.cut -> {
                                        evaluateJavascript("editorCopySelection()") { result ->
                                            val text = result?.trim()?.removeSurrounding("\"")
                                                ?.replace("\\n", "\n")
                                                ?.replace("\\t", "\t")
                                                ?.replace("\\r", "\r")
                                                ?.replace("\\\\", "\\")
                                            if (!text.isNullOrBlank()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("text", text))
                                            }
                                        }
                                        mode?.finish()
                                        return true
                                    }
                                    android.R.id.selectAll -> {
                                        evaluateJavascript("editor.execCommand('selectAll')", null)
                                        return true
                                    }
                                }
                                return callback?.onActionItemClicked(mode, item) ?: false
                            }

                            override fun onDestroyActionMode(mode: ActionMode?) {
                                callback?.onDestroyActionMode(mode)
                            }
                        }
                        return super.startActionMode(wrappedCallback)
                    }

                    override fun startActionMode(callback: ActionMode.Callback?, type: Int): ActionMode {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.hideSoftInputFromWindow(windowToken, 0)
                        val wrappedCallback = object : ActionMode.Callback {
                            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                                imm.hideSoftInputFromWindow(windowToken, 0)
                                menu?.add(Menu.NONE, MENU_ID_TRANSLATE, Menu.NONE, "Translate")
                                return callback?.onCreateActionMode(mode, menu) ?: true
                            }

                            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                                return callback?.onPrepareActionMode(mode, menu) ?: false
                            }

                            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
                                when (item?.itemId) {
                                    MENU_ID_TRANSLATE -> {
                                        evaluateJavascript("(function(){var s=editor.getSelection();return s||''})()") { result ->
                                            val text = result?.trim()?.removeSurrounding("\"")
                                                ?.replace("\\n", "\n")
                                                ?.replace("\\t", "\t")
                                                ?.replace("\\r", "\r")
                                                ?.replace("\\\\", "\\")
                                            if (!text.isNullOrBlank()) {
                                                viewModel.bridge.onTranslateRequest(text)
                                            }
                                        }
                                        mode?.finish()
                                        return true
                                    }
                                    android.R.id.copy -> {
                                        evaluateJavascript("editorCopySelection()") { result ->
                                            val text = result?.trim()?.removeSurrounding("\"")
                                                ?.replace("\\n", "\n")
                                                ?.replace("\\t", "\t")
                                                ?.replace("\\r", "\r")
                                                ?.replace("\\\\", "\\")
                                            if (!text.isNullOrBlank()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("text", text))
                                            }
                                        }
                                        mode?.finish()
                                        return true
                                    }
                                    android.R.id.cut -> {
                                        evaluateJavascript("editorCopySelection()") { result ->
                                            val text = result?.trim()?.removeSurrounding("\"")
                                                ?.replace("\\n", "\n")
                                                ?.replace("\\t", "\t")
                                                ?.replace("\\r", "\r")
                                                ?.replace("\\\\", "\\")
                                            if (!text.isNullOrBlank()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("text", text))
                                            }
                                        }
                                        mode?.finish()
                                        return true
                                    }
                                    android.R.id.selectAll -> {
                                        evaluateJavascript("editor.execCommand('selectAll')", null)
                                        return true
                                    }
                                }
                                return callback?.onActionItemClicked(mode, item) ?: false
                            }

                            override fun onDestroyActionMode(mode: ActionMode?) {
                                callback?.onDestroyActionMode(mode)
                            }
                        }
                        return super.startActionMode(wrappedCallback, type)
                    }
                }.apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(Color.TRANSPARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    settings.allowContentAccess = true
                    isLongClickable = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            viewModel.onWebViewReady()
                            view?.evaluateJavascript("refreshEditorLayout()", null)
                            view?.postDelayed({ view.evaluateJavascript("refreshEditorLayout()", null) }, 300)
                        }
                    }
                    webChromeClient = WebChromeClient()
                    addJavascriptInterface(kmpJsBridge, "kmpJsBridge")
                    loadUrl("file:///android_asset/editor/index.html")
                    webViewRef = this
                }
            },
            update = { wv ->
                isReadOnlyRef.value = state.isReadOnly
                wv.isFocusableInTouchMode = !state.isReadOnly
                if (state.isReadOnly && wv.hasFocus()) {
                    wv.clearFocus()
                }
                if (state.isEditorReady && !state.isLoading && !state.isContentPushed && (state.filePath.isNotBlank() || state.fileName.isNotBlank())) {
                    viewModel.pushContentToWebView()
                }
            }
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

private class KmpJsBridge(
    private val bridge: EditorJsBridge
) {
    private val handler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun callNative(methodName: String, params: String) {
        val p = params.takeIf { it.isNotBlank() }?.let {
            runCatching { bridgeJson.parseToJsonElement(it).jsonObject }.getOrNull()
        }
        handler.post {
            when (methodName) {
                "onEditorReady" -> bridge.onEditorReady()
                "onContentChanged" -> bridge.onContentChanged()
                "onContentReverted" -> bridge.onContentReverted()
                "onHistoryChanged" -> bridge.onHistoryChanged(
                    p?.get("canUndo")?.jsonPrimitive?.boolean ?: false,
                    p?.get("canRedo")?.jsonPrimitive?.boolean ?: false
                )
                "onSaveRequest" -> bridge.onSaveRequest()
                "onCursorInfo" -> bridge.onCursorInfo(
                    p?.get("line")?.jsonPrimitive?.int ?: 0,
                    p?.get("column")?.jsonPrimitive?.int ?: 0,
                    p?.get("lineCount")?.jsonPrimitive?.int ?: 0,
                    p?.get("charCount")?.jsonPrimitive?.int ?: 0,
                    p?.get("languageName")?.jsonPrimitive?.content ?: ""
                )
                "onSearchResult" -> bridge.onSearchResult(
                    p?.get("count")?.jsonPrimitive?.int ?: 0,
                    p?.get("currentIndex")?.jsonPrimitive?.int ?: 0
                )
                "onTranslateRequest" -> {
                    val text = p?.get("selectedText")?.jsonPrimitive?.content ?: ""
                    bridge.onTranslateRequest(text)
                }
                "onCopyRequest" -> {
                    val text = p?.get("selectedText")?.jsonPrimitive?.content ?: ""
                    bridge.onCopyRequest(text)
                }
            }
        }
    }
}