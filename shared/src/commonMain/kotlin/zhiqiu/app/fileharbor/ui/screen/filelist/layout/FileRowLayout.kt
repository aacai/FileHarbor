package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val CompactIcon = 20.dp
private val RegularIcon = 24.dp

@Composable
internal fun FileRowLayout(
    name: String,
    metadata: String,
    nameStyle: TextStyle,
    metadataStyle: TextStyle,
    dense: Boolean,
    gap: Dp,
    modifier: Modifier,
    leading: @Composable () -> Unit = {},
    thumbnail: @Composable (Modifier) -> Unit,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        thumbnail(Modifier.size(if (dense) CompactIcon else RegularIcon))
        Spacer(Modifier.width(gap))
        leading()
        Column(Modifier.weight(1f)) {
            BasicText(name, style = nameStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (name != ".." && metadata.isNotEmpty()) {
                BasicText(metadata, style = metadataStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
