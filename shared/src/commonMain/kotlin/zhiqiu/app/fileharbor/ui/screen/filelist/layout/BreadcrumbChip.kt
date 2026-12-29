package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import zhiqiu.applewidgets.kmp.oink.theme.OinkColors
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BreadcrumbChip(
    seg: BreadcrumbSegment,
    isCurrent: Boolean,
    compact: Boolean,
    colors: OinkColors,
    caption: TextStyle,
    onSegmentClick: (String) -> Unit,
    onSegmentLongPress: (String) -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(shape)
            .then(
                if (isCurrent) {
                    Modifier.background(
                        colors.well.copy(alpha = 0.85f),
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
    ) {
        BasicText(
            text = seg.label,
            style = caption.copy(
                fontSize = if (compact) 11.sp else 13.sp,
                color = if (isCurrent) colors.text else colors.text2,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
