package zhiqiu.app.fileobservers.ui.screen.arscviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import zhiqiu.app.fileobservers.ui.m3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.arsc_xml_editor_title
import fileobserverskm.shared.generated.resources.editor_read_only
import fileobserverskm.shared.generated.resources.editor_search
import org.jetbrains.compose.resources.stringResource
import zhiqiu.codeeditor.NativeEditorEvent
import zhiqiu.codeeditor.NativeEditorState
import zhiqiu.codeeditor.NativeEditorViewModel



/**
 * ARSC content XML 编辑顶栏：对齐 [TextEditorTopBar] / Smali 编辑页能力
 *（搜索、只读、撤销/重做），主动作是 ✓ 应用回 edits，不是写盘。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArscXmlEditorTopBar(
    typeName: String,
    editorState: NativeEditorState,
    editorViewModel: NativeEditorViewModel,
    onBack: () -> Unit,
    onApply: () -> Unit,
    onOpenSearch: () -> Unit,
    onGoToLine: () -> Unit = {},
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val titleLabel = if (editorState.isModified) "$typeName *" else typeName

    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = titleLabel,
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.accent, fontSize = 14.sp, fontFamily = FontFamily.Monospace),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                BasicText(
                    text = stringResource(Res.string.arsc_xml_editor_title),
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2),
                    maxLines = 1
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            IconButton(onClick = { editorViewModel.onEvent(NativeEditorEvent.ToggleReadOnly) }) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = stringResource(Res.string.editor_read_only),
                    tint =
                        if (editorState.isReadOnly) {
                            OinkTheme.colors.accent
                        } else {
                            OinkTheme.colors.text.copy(alpha = 0.38f)
                        },
                )
            }
            IconButton(onClick = onOpenSearch) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = stringResource(Res.string.editor_search),
                )
            }
            IconButton(
                onClick = onApply,
                enabled = editorState.isModified && !editorState.isReadOnly,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Apply",
                    tint =
                        if (editorState.isModified && !editorState.isReadOnly) {
                            OinkTheme.colors.accent
                        } else {
                            OinkTheme.colors.text.copy(alpha = 0.38f)
                        },
                )
            }
            Box {
                IconButton(onClick = { showMoreMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More")
                }
                LiquidGlassDropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                ) {
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = "Undo",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = {
                            showMoreMenu = false
                            editorViewModel.onEvent(NativeEditorEvent.Undo)
                        },
                        enabled = editorState.canUndo,
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
                        },
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = "Redo",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = {
                            showMoreMenu = false
                            editorViewModel.onEvent(NativeEditorEvent.Redo)
                        },
                        enabled = editorState.canRedo,
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = null)
                        },
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = stringResource(Res.string.editor_search),
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = {
                            showMoreMenu = false
                            onOpenSearch()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                    )
                    LiquidGlassDropdownMenuItem(
                        text = { BasicText(
                            text = "Go to Line",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        ) },
                        onClick = {
                            showMoreMenu = false
                            onGoToLine()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.MoreVert, contentDescription = null)
                        },
                    )
                }
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = OinkTheme.colors.surface,
            ),
    )
}
