package zhiqiu.app.fileobservers.ui.screen.filelist.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.ui.screen.filelist.BreadcrumbSegment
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
) {
    val segments = remember(path) { splitPathForBreadcrumb(path) }
    val scrollState = rememberScrollState()
    LaunchedEffect(path) {
        scrollState.scrollTo(scrollState.maxValue)
    }
    val separator = if (path.contains('\\')) "\\" else "/"
    Row(
        modifier = modifier
            .horizontalScroll(scrollState)
            .padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        segments.forEachIndexed { index, seg ->
            if (index > 0) {
                Text(
                    text = separator,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = seg.label,
                style = MaterialTheme.typography.titleSmall,
                color = if (index == segments.lastIndex) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .combinedClickable(
                        onClick = { onSegmentClick(seg.path) },
                        onLongClick = { onSegmentLongPress(seg.path) },
                    )
                    .padding(horizontal = 2.dp, vertical = 6.dp)
            )
        }
    }
}
