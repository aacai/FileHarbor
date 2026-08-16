package zhiqiu.app.fileobservers

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.render.EditorTheme
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.components.NativeEditorPreviewContent

/**
 * 独立预览入口：使用内嵌示例代码渲染原生编辑器预览内容（不打开文件、不初始化 KCEF/WebView）。
 *
 * 运行：./gradlew :desktopApp:run -Ppreview=true
 */
fun main() = application {
    // macOS：让预览窗口标题栏跟随系统深浅色
    if (System.getProperty("os.name").lowercase().contains("mac")) {
        System.setProperty("apple.awt.application.appearance", "system")
    }

    Window(
        onCloseRequest = { exitApplication() },
        title = "Native Editor Preview",
        state = WindowState(width = 1000.dp, height = 720.dp)
    ) {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                NativeEditorPreviewContent(theme = EditorTheme.dark())
            }
        }
    }
}
