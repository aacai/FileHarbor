package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

@Composable
internal fun <T> FileActionGrid(
    actions: List<T>,
    columns: Int,
    gap: Dp,
    destructive: (T) -> Boolean,
    item: @Composable (T, Modifier) -> Unit,
) {
    actions.sortedBy(destructive).chunked(columns).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            row.forEach { item(it, Modifier.weight(1f)) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
