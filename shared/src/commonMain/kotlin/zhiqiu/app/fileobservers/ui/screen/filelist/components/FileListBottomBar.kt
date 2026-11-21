package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.selected_count
import fileobserverskm.shared.generated.resources.sync_directory
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.basic.OinkButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonSize
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant
import zhiqiu.applewidgets.kmp.oink.basic.OinkIcon
import zhiqiu.applewidgets.kmp.oink.basic.OinkIconButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.layout.OinkTabBarDefaults
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

/**
 * 文件列表底栏常驻：
 * - 未多选：显示「同步目录」操作
 * - 多选中：整条变成取消多选的叉
 */
@Composable
fun FileListBottomBar(
    selectedCount: Int = 0,
    onSync: () -> Unit = {},
    onCancelSelection: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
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
        if (selectedCount > 0) {
            OinkText(
                text = stringResource(Res.string.selected_count, selectedCount),
                style = OinkTheme.textStyles.caption,
                color = OinkTheme.colors.text2,
            )
            Spacer(modifier = Modifier.weight(1f))
            OinkIconButton(
                icon = Icons.Default.Close,
                onClick = onCancelSelection,
                contentDescription = stringResource(Res.string.cancel),
                size = OinkButtonSize.Sm,
                variant = OinkButtonVariant.Ghost,
            )
        } else {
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
        }
    }
}
