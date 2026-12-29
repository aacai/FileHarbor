package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PaneDividerWidth = 1.dp

@Composable
internal fun FilePaneLayout(
    count: Int,
    divider: Color,
    modifier: Modifier,
    bottomBar: @Composable () -> Unit,
    panel: @Composable (Int, Modifier) -> Unit,
) {
    Column(modifier) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            repeat(count) { index ->
                if (index > 0) {
                    Box(Modifier.fillMaxHeight().width(PaneDividerWidth).background(divider))
                }
                panel(index, Modifier.weight(1f))
            }
        }
        bottomBar()
    }
}
