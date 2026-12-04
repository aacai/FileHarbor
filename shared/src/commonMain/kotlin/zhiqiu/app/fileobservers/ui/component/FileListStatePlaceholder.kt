package zhiqiu.app.fileobservers.ui.component
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.domain.model.FileListState

/**
 * 文件列表通用占位组件：统一渲染 [FileListState] 的加载/错误/空三种状态，
 * 并在 Success 时通过 [content] 回调渲染文件列表（回调参数为已加载的文件列表）。
 *
 * 文本与样式均可覆盖，以兼容不同视图的既有展示，不改动原有逻辑/文案。
 *
 * @param loadingText 加载中提示文案
 * @param errorText 错误态文案构造（传入 [FileListState.Error.message]）
 * @param emptyText 空列表提示文案
 * @param textStyle 占位文案统一样式
 * @param content Success 态列表内容，参数为 [FileListState.Success.files]
 */
@Composable
fun FileListStatePlaceholder(
    state: FileListState,
    modifier: Modifier = Modifier,
    loadingText: String = "加载中…",
    errorText: (String) -> String = { "错误：$it" },
    emptyText: String = "文件夹为空",
    textStyle: TextStyle = OinkTheme.textStyles.body,
    content: @Composable (files: List<FileInfo>) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (state) {
            is FileListState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BasicText(
                    text = loadingText,
                    style = textStyle.copy(color = OinkTheme.colors.text2)
                )
            }

            is FileListState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SelectionContainer {
                    BasicText(
                        text = errorText(state.message),
                        style = textStyle.copy(color = OinkTheme.colors.danger)
                    )
                }
            }

            is FileListState.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BasicText(
                    text = emptyText,
                    style = textStyle.copy(color = OinkTheme.colors.text2)
                )
            }

            is FileListState.Success -> content(state.files)
        }
    }
}
