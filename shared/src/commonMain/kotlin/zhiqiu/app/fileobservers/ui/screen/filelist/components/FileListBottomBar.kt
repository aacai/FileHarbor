package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.selected_count
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonSize
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant
import zhiqiu.applewidgets.kmp.oink.basic.OinkIconButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.layout.OinkTabBarDefaults
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

/**
 * 多选底栏：只在多选时出现，唯一操作是右侧的叉取消多选。
 * 同步动作放在顶栏，不占底栏。
 */
@Composable
fun FileListBottomBar(
    selectedCount: Int,
    onCancelSelection: () -> Unit,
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
    }
}
