package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import javafx.application.Platform
import javafx.concurrent.Worker
import javafx.embed.swing.JFXPanel
import javafx.scene.Group
import javafx.scene.Scene
import javafx.scene.input.ScrollEvent
import javafx.scene.web.WebEngine
import javafx.scene.web.WebView
import netscape.javascript.JSObject
import java.awt.BorderLayout
import java.awt.Dimension
import javax.swing.JPanel
import javax.swing.SwingUtilities

@Composable
actual fun EditorWebView(
    viewModel: zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel,
    modifier: Modifier
) {
    val state by viewModel.state.collectAsState()
    var contentPushed by remember { mutableStateOf(false) }
    var webEngine by remember { mutableStateOf<WebEngine?>(null) }

    val bridge = remember(viewModel) {
        JavaFxNativeBridge(viewModel)
    }

    LaunchedEffect(webEngine) {
        if (webEngine != null && !state.isEditorReady) {
            viewModel.onWebViewReady()
        }
    }

    LaunchedEffect(state.isEditorReady, state.isLoading, state.filePath, state.fileName) {
        if (state.isEditorReady && !state.isLoading && !contentPushed && (state.filePath.isNotBlank() || state.fileName.isNotBlank())) {
            viewModel.pushContentToWebView()
            contentPushed = true
        }
    }

    viewModel.jsExecutor = { js ->
        Platform.runLater {
            webEngine?.executeScript(js)
        }
    }
    viewModel.jsEvaluator = { js, callback ->
        Platform.runLater {
            try {
                val result = webEngine?.executeScript(js)
                callback(result?.toString() ?: "null")
            } catch (e: Exception) {
                callback("null")
            }
        }
    }

    val swingPanel = remember {
        JPanel(BorderLayout()).also {
            it.preferredSize = Dimension(800, 600)
            it.isDoubleBuffered = true
            it.isOpaque = true
        }
    }

    DisposableEffect(Unit) {
        var jfxPanelRef: JFXPanel? = null
        var webViewRef: WebView? = null
        var disposed = false

        SwingUtilities.invokeLater {
            if (disposed) return@invokeLater

            val jfxPanel = JFXPanel()
            jfxPanelRef = jfxPanel
            jfxPanel.isDoubleBuffered = true

            swingPanel.add(jfxPanel, BorderLayout.CENTER)
            swingPanel.revalidate()
            swingPanel.repaint()

            Platform.runLater {
                if (disposed) return@runLater

                val webView = WebView()
                webViewRef = webView
                val engine = webView.engine
                engine.isJavaScriptEnabled = true

                webView.addEventFilter(ScrollEvent.ANY) { event ->
                    if (event.isInertia) {
                        event.consume()
                        val deltaY = event.deltaY
                        if (deltaY != 0.0) {
                            engine.executeScript("if(window.__scrollBy)window.__scrollBy($deltaY)")
                        }
                    }
                }

                engine.loadWorker.stateProperty().addListener { _, _, newState ->
                    if (newState == Worker.State.SUCCEEDED && !disposed) {
                        val window = engine.executeScript("window") as JSObject
                        window.setMember("_nativeBridge", bridge)
                        engine.executeScript(
                            """
                            window.NativeBridge = {
                                onEditorReady: function() { window._nativeBridge.onEditorReady(); },
                                onContentChanged: function() { window._nativeBridge.onContentChanged(); },
                                onContentReverted: function() { window._nativeBridge.onContentReverted(); },
                                onHistoryChanged: function(canUndo, canRedo) { window._nativeBridge.onHistoryChanged(canUndo, canRedo); },
                                onSaveRequest: function() { window._nativeBridge.onSaveRequest(); },
                                onCursorInfo: function(line, column, lineCount, charCount, languageName) { window._nativeBridge.onCursorInfo(line, column, lineCount, charCount, languageName); },
                                onSearchResult: function(count, currentIndex) { window._nativeBridge.onSearchResult(count, currentIndex); },
                                onTranslateRequest: function(selectedText) { window._nativeBridge.onTranslateRequest(decodeURIComponent(selectedText)); }
                            };
                            """.trimIndent()
                        )
                        webEngine = engine
                    }
                }

                val url = Thread.currentThread().contextClassLoader
                    ?.getResource("editor/index.html")
                if (url != null) {
                    engine.load(url.toExternalForm())
                }

                val scene = Scene(Group(webView))
                jfxPanel.scene = scene
            }
        }

        onDispose {
            disposed = true
            webEngine = null
            jfxPanelRef?.let { jfxPanel ->
                Platform.runLater {
                    try {
                        webViewRef?.engine?.loadWorker?.cancel()
                        webViewRef?.engine?.load("about:blank")
                        jfxPanel.scene = Scene(Group())
                    } catch (_: Exception) {}
                }
                swingPanel.remove(jfxPanel)
                swingPanel.revalidate()
                swingPanel.repaint()
            }
            webViewRef = null
        }
    }

    SwingPanel(
        factory = { swingPanel },
        modifier = modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { change -> change.consume() }
                }
            }
        }
    )
}

class JavaFxNativeBridge(
    private val viewModel: zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel
) {
    fun onEditorReady() {
        viewModel.bridge.onEditorReady()
    }

    fun onContentChanged() {
        viewModel.bridge.onContentChanged()
    }

    fun onContentReverted() {
        viewModel.bridge.onContentReverted()
    }

    fun onHistoryChanged(canUndo: Boolean, canRedo: Boolean) {
        viewModel.bridge.onHistoryChanged(canUndo, canRedo)
    }

    fun onSaveRequest() {
        viewModel.bridge.onSaveRequest()
    }

    fun onCursorInfo(line: Int, column: Int, lineCount: Int, charCount: Int, languageName: String) {
        viewModel.bridge.onCursorInfo(line, column, lineCount, charCount, languageName)
    }

    fun onSearchResult(count: Int, currentIndex: Int) {
        viewModel.bridge.onSearchResult(count, currentIndex)
    }

    fun onTranslateRequest(selectedText: String) {
        viewModel.bridge.onTranslateRequest(selectedText)
    }
}