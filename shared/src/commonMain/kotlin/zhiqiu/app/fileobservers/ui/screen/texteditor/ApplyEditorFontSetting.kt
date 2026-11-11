package zhiqiu.app.fileobservers.ui.screen.texteditor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorViewModel

/** 把设置里的编辑器字体同步到 [NativeEditorViewModel]。 */
@Composable
fun ApplyEditorFontSetting(viewModel: NativeEditorViewModel) {
    val settings = LocalSettingsRepository.current
    val fontId by settings.editorFont.collectAsState(
        initial = SettingsRepository.VALUE_EDITOR_FONT_DEFAULT,
    )
    LaunchedEffect(fontId) {
        viewModel.onEvent(NativeEditorEvent.FontFamilyChanged(fontId))
    }
}
