package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Transform
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copy
import fileobserverskm.shared.generated.resources.delete
import fileobserverskm.shared.generated.resources.move
import fileobserverskm.shared.generated.resources.rename
import fileobserverskm.shared.generated.resources.selected_count
import fileobserverskm.shared.generated.resources.sync_directory
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.basic.OinkBadge
import zhiqiu.applewidgets.kmp.oink.basic.OinkBadgeVariant
import zhiqiu.applewidgets.kmp.oink.basic.OinkButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonSize
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant
import zhiqiu.applewidgets.kmp.oink.basic.OinkIcon
import zhiqiu.applewidgets.kmp.oink.basic.OinkIconButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.layout.OinkTabBarDefaults
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

private data class ActionItem(
    val key: String,
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val danger: Boolean = false,
)

/**
 * 文件列表底栏：整条宽度是栏本身，操作项用 Oink 的紧凑按钮样式。
 * - 有选中：已选 N 项 + 同步目录 + 复制/移动/重命名/批量/删除
 * - 无选中：只显示「同步目录」（把另一窗导航到活跃窗当前文件夹）
 */
@Composable
fun FileListBottomBar(
    selectedCount: Int = 0,
    onSync: () -> Unit = {},
    onCopy: () -> Unit = {},
    onMove: () -> Unit = {},
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {},
    onBatchProcess: () -> Unit = {},
    /** 本地↔FTP 时可由调用方换成「上传/下载」等语义文案 */
    copyLabel: String = stringResource(Res.string.copy),
    moveLabel: String = stringResource(Res.string.move),
    modifier: Modifier = Modifier,
) {
    val hasSelection = selectedCount > 0
    val colors = OinkTabBarDefaults.colors()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(OinkTabBarDefaults.Height)
            .background(colors.container)
            .drawBehind {
                val stroke = OinkMetrics.Hairline.toPx()
                drawLine(
                    color = colors.border,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = stroke,
                )
            }
            .padding(horizontal = OinkMetrics.Space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasSelection) {
            OinkBadge(
                text = stringResource(Res.string.selected_count, selectedCount),
                variant = OinkBadgeVariant.Accent,
            )
            Spacer(modifier = Modifier.width(OinkMetrics.Space2))
        }

        OinkButton(
            onClick = onSync,
            variant = OinkButtonVariant.Ghost,
            size = OinkButtonSize.Sm,
        ) {
            OinkIcon(Icons.Default.Sync, contentDescription = null, size = 16.dp)
            Spacer(modifier = Modifier.width(OinkMetrics.Space1))
            OinkText(
                text = stringResource(Res.string.sync_directory),
                style = OinkTheme.textStyles.caption,
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        if (hasSelection) {
            val actions = listOf(
                ActionItem("copy", Icons.Default.ContentCopy, copyLabel, onCopy),
                ActionItem("move", Icons.Default.DriveFileMove, moveLabel, onMove),
                ActionItem("rename", Icons.Default.Edit, stringResource(Res.string.rename), onRename),
                ActionItem("batch", Icons.Default.Transform, "批量处理", onBatchProcess),
                ActionItem("delete", Icons.Default.Delete, stringResource(Res.string.delete), onDelete, danger = true),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(OinkMetrics.Space1)) {
                actions.forEach { action ->
                    OinkIconButton(
                        icon = action.icon,
                        onClick = action.onClick,
                        contentDescription = action.label,
                        size = OinkButtonSize.Sm,
                        variant = if (action.danger) OinkButtonVariant.Danger else OinkButtonVariant.Ghost,
                    )
                }
            }
        }
    }
}
