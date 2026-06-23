package zhiqiu.app.fileobservers.ui.screen.texteditor.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zhiqiu.app.fileobservers.ui.screen.texteditor.TextEditorViewModel

@Composable
expect fun EditorWebView(
    viewModel: TextEditorViewModel,
    modifier: Modifier = Modifier
)