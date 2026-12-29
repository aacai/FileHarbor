package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
internal fun FileSelectionBar(
    selectedCount: Int,
    modifier: Modifier,
    count: @Composable (Int) -> Unit,
    cancel: @Composable () -> Unit,
    sync: @Composable () -> Unit,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (selectedCount > 0) {
            count(selectedCount)
            Spacer(Modifier.weight(1f))
            cancel()
        } else {
            sync()
        }
    }
}
