package zhiqiu.app.fileobservers.ui.screen.desktopfilelist.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun DesktopAddressBar(
    path: String,
    onNavigate: (String) -> Unit,
    onCopyPath: () -> Unit,
    onAddToFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    val segments = pathToSegments(path)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            segments.forEachIndexed { index, (name, segmentPath) ->
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (index == segments.lastIndex) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clickable { onNavigate(segmentPath) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
                if (index < segments.lastIndex) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.padding(horizontal = 0.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            Row(
                modifier = Modifier.padding(start = 4.dp)
            ) {
                IconButton(
                    onClick = onCopyPath,
                    modifier = Modifier.padding(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Path",
                        modifier = Modifier.padding(0.dp)
                    )
                }
                IconButton(
                    onClick = onAddToFavorites,
                    modifier = Modifier.padding(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.StarBorder,
                        contentDescription = "Add to Favorites",
                        modifier = Modifier.padding(0.dp)
                    )
                }
            }
        }
    }
}

private fun pathToSegments(path: String): List<Pair<String, String>> {
    val segments = mutableListOf<Pair<String, String>>()
    if (path == "/") {
        segments.add("/" to "/")
        return segments
    }
    val parts = path.trimEnd('/').split("/").filter { it.isNotEmpty() }
    var current = ""
    segments.add("/" to "/")
    for (part in parts) {
        current = if (current == "/") "/$part" else "$current/$part"
        segments.add(part to current)
    }
    return segments
}