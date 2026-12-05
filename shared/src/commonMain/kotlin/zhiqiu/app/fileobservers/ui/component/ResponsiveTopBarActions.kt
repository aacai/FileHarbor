package zhiqiu.app.fileobservers.ui.component
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import zhiqiu.app.fileobservers.ui.m3.LocalContentColor
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * 单个 TopBar 动作项。
 * 内联区以图标按钮展示；放不下时进入 MoreVert 下拉菜单（图标 + 文字）。
 */
data class TopBarItem(
    val key: String,
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val tint: Color? = null,
)

/**
 * 响应式 TopBar 动作区：测量可用宽度，每个图标按钮约 48dp，
 * 贪心放入尽可能多的内联按钮，放不下的收进溢出菜单。
 * 不再依赖 WindowSizeClass 的硬编码分支，桌面与移动统一处理。
 */
@Composable
fun ResponsiveTopBarActions(
    items: List<TopBarItem>,
    modifier: Modifier = Modifier,
    minInline: Int = 1,
) {
    if (items.isEmpty()) return
    var overflowExpanded by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier = modifier) {
        val itemWidth = 48.dp
        val overflowWidth = 48.dp
        val avail = maxWidth
        val inlineCount = if (itemWidth * items.size <= avail) {
            items.size
        } else {
            ((avail - overflowWidth) / itemWidth)
                .toInt()
                .coerceAtLeast(minInline)
                .coerceAtMost(items.size)
        }
        val inline = items.take(inlineCount)
        val overflow = items.drop(inlineCount)
        Row(verticalAlignment = Alignment.CenterVertically) {
            inline.forEach { item ->
                IconButton(onClick = item.onClick, enabled = item.enabled) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = item.tint ?: LocalContentColor.current,
                    )
                }
            }
            if (overflow.isNotEmpty()) {
                Box {
                    IconButton(onClick = { overflowExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More")
                    }
                    LiquidGlassDropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                    ) {
                        overflow.forEach { item ->
                            LiquidGlassDropdownMenuItem(
                                leadingIcon = { Icon(item.icon, contentDescription = null) },
                                text = { BasicText(
                                    text = item.label,
                                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                ) },
                                enabled = item.enabled,
                                onClick = {
                                    overflowExpanded = false
                                    item.onClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
