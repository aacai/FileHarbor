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
import java.net.URLDecoder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.translate_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.TranslateUtils
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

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

    val isReadOnlyRef = remember { mutableStateOf(false) }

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
            TranslateUtils.translate(text, sourceLang, targetLang)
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
                        }
                    }
                    webChromeClient = WebChromeClient()
                    addJavascriptInterface(AndroidEditorBridge(viewModel, context), "NativeBridge")
                    loadUrl("file:///android_asset/editor/index.html")
                }
            },
            update = { wv ->
                isReadOnlyRef.value = state.isReadOnly
                wv.isFocusableInTouchMode = !state.isReadOnly
                if (state.isReadOnly && wv.hasFocus()) {
                    wv.clearFocus()
                }
                viewModel.jsExecutor = { js ->
                    wv.evaluateJavascript(js, null)
                }
                viewModel.jsEvaluator = { js, callback ->
                    wv.evaluateJavascript(js) { result -> callback(result) }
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
                        TranslateUtils.translate(translateSelectedText ?: "", lang, translateTargetLang)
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
                        TranslateUtils.translate(translateSelectedText ?: "", translateSourceLang, lang)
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
                        TranslateUtils.translate(translateSelectedText ?: "", translateSourceLang, translateTargetLang)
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
                        TranslateUtils.translate(splitText, translateSourceLang, translateTargetLang)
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

private val translateLanguages = listOf(
    "zh-CN" to "中文",
    "en" to "English",
    "ja" to "日本語",
    "ko" to "한국어",
    "fr" to "Français",
    "de" to "Deutsch",
    "es" to "Español",
    "ru" to "Русский",
    "pt" to "Português",
    "it" to "Italiano",
    "ar" to "العربية",
)

private fun splitCamelCase(text: String): String {
    return text.replace(Regex("([a-z])([A-Z])"), "$1 $2")
        .replace(Regex("([A-Z]+)([A-Z][a-z])"), "$1 $2")
}

private fun splitSnakeCase(text: String): String {
    return text.replace("_", " ")
}

private fun detectSourceLang(text: String): String {
    val chineseCount = text.count { it.code in 0x4E00..0x9FFF }
    val totalLetters = text.count { it.isLetter() }
    return if (totalLetters > 0 && chineseCount.toFloat() / totalLetters > 0.3f) "zh-CN" else "en"
}

private fun autoTargetLang(sourceLang: String): String {
    return if (sourceLang == "zh-CN") "en" else "zh-CN"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TranslateResultDialog(
    sourceText: String,
    translatedResult: String?,
    isTranslating: Boolean,
    error: String?,
    sourceLang: String,
    targetLang: String,
    onSourceLangChange: (String) -> Unit,
    onTargetLangChange: (String) -> Unit,
    onSwapLangs: () -> Unit,
    onSplitText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.translate_title)) },
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.close))
            }
        }
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageDropdown(
                    selectedCode = sourceLang,
                    onSelected = onSourceLangChange,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = onSwapLangs) {
                    Icon(
                        Icons.Default.SwapHoriz,
                        contentDescription = "swap languages"
                    )
                }

                LanguageDropdown(
                    selectedCode = targetLang,
                    onSelected = onTargetLangChange,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sourceText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { clipboardManager.setText(AnnotatedString(sourceText)) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "copy source",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when {
                isTranslating -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(24.dp).width(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
                error != null -> {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                translatedResult != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = translatedResult,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { clipboardManager.setText(AnnotatedString(translatedResult)) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "copy result",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = { onSplitText(splitCamelCase(sourceText)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("aB → a B")
                }
                TextButton(
                    onClick = { onSplitText(splitSnakeCase(sourceText)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("a_b → a b")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    selectedCode: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val displayName = translateLanguages.find { it.first == selectedCode }?.second ?: selectedCode

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = displayName,
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            translateLanguages.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelected(code)
                        expanded = false
                    }
                )
            }
        }
    }
}

private class AndroidEditorBridge(
    private val viewModel: TextEditorViewModel,
    private val context: Context
) {
    private val handler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onEditorReady() {
        handler.post { viewModel.bridge.onEditorReady() }
    }

    @JavascriptInterface
    fun onContentChanged() {
        handler.post { viewModel.bridge.onContentChanged() }
    }

    @JavascriptInterface
    fun onContentReverted() {
        handler.post { viewModel.bridge.onContentReverted() }
    }

    @JavascriptInterface
    fun onHistoryChanged(canUndo: Boolean, canRedo: Boolean) {
        handler.post { viewModel.bridge.onHistoryChanged(canUndo, canRedo) }
    }

    @JavascriptInterface
    fun onSaveRequest() {
        handler.post { viewModel.bridge.onSaveRequest() }
    }

    @JavascriptInterface
    fun onCursorInfo(line: Int, column: Int, lineCount: Int, charCount: Int, languageName: String) {
        handler.post { viewModel.bridge.onCursorInfo(line, column, lineCount, charCount, languageName) }
    }

    @JavascriptInterface
    fun onSearchResult(count: Int, currentIndex: Int) {
        handler.post { viewModel.bridge.onSearchResult(count, currentIndex) }
    }

    @JavascriptInterface
    fun onTranslateRequest(selectedText: String) {
        val decoded = runCatching { URLDecoder.decode(selectedText, "UTF-8") }.getOrDefault(selectedText)
        handler.post { viewModel.bridge.onTranslateRequest(decoded) }
    }

    @JavascriptInterface
    fun onCopyRequest(selectedText: String) {
        val decoded = runCatching { URLDecoder.decode(selectedText, "UTF-8") }.getOrDefault(selectedText)
        handler.post {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("text", decoded))
            viewModel.bridge.onCopyRequest(decoded)
        }
    }
}