package zhiqiu.app.fileobservers.ui.screen.texteditor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorViewModel
import zhiqiu.codeeditor.components.availableEditorFonts

/** 状态栏点击：循环切换下一款可用字体，并写入设置。 */
fun cycleEditorFont(
    viewModel: NativeEditorViewModel,
    settings: SettingsRepository,
    scope: CoroutineScope,
) {
    val fonts = availableEditorFonts()
    if (fonts.isEmpty()) return
    val current = viewModel.state.value.fontFamilyId
    val idx = fonts.indexOfFirst { it.id == current }.let { if (it < 0) 0 else it }
    val next = fonts[(idx + 1) % fonts.size].id
    viewModel.onEvent(NativeEditorEvent.FontFamilyChanged(next))
    scope.launch { settings.setEditorFont(next) }
}
