package zhiqiu.app.fileobservers.ui.screen.filelist.components
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import zhiqiu.app.fileobservers.ui.m3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.ui.screen.filelist.splitPathForBreadcrumb

/**
 * 可点击的文件路径面包屑。
 * - 短按某段：跳转至该段前缀路径（onSegmentClick）。
 * - 长按某段：复制该段路径（onSegmentLongPress）。
 * 长路径自动横向滚动并将当前目录保持在可视区域（起始段向左滚出）。
 */
@Composable
fun PathBreadcrumb(
    path: String,
    onSegmentClick: (String) -> Unit,
    onSegmentLongPress: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val crumbFontSize = if (compact) 11.sp else 13.sp
    val crumbIconSize = if (compact) 14.dp else 16.dp
    val segments = remember(path) { splitPathForBreadcrumb(path) }
    val scrollState = rememberScrollState()
    // path 变了还不够：要等横向布局算出新的 maxValue，再滚到末尾，否则常见滚不动。
    LaunchedEffect(path, scrollState.maxValue) {
        scrollState.scrollTo(scrollState.maxValue)
    }
    Row(
        modifier = modifier
            .horizontalScroll(scrollState)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEachIndexed { index, seg ->
            if (index > 0) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(crumbIconSize),
                    tint = OinkTheme.colors.text2.copy(alpha = 0.55f),
                )
            }
            val isCurrent = index == segments.lastIndex
            val shape = RoundedCornerShape(8.dp)
            BasicText(
                text = seg.label,
                modifier = Modifier
                    .clip(shape)
                    .then(
                        if (isCurrent) {
                            Modifier.background(
                                OinkTheme.colors.well.copy(alpha = 0.85f),
                                shape,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .combinedClickable(
                        onClick = { onSegmentClick(seg.path) },
                        onLongClick = { onSegmentLongPress(seg.path) },
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                style = OinkTheme.textStyles.caption.copy(
                    fontSize = crumbFontSize,
                    color = if (isCurrent) OinkTheme.colors.text else OinkTheme.colors.text2,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
