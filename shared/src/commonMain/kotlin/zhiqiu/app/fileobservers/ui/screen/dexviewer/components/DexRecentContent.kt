package zhiqiu.app.fileobservers.ui.screen.dexviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import zhiqiu.app.fileobservers.ui.m3.FilterChip
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.ui.screen.dexviewer.RecentClassEntry
import zhiqiu.app.fileobservers.ui.screen.dexviewer.RecentSortOrder

@Composable
fun DexRecentContent(
    recentClasses: List<RecentClassEntry>,
    sortOrder: RecentSortOrder,
    onSortOrderChanged: (RecentSortOrder) -> Unit,
    onClearAll: () -> Unit,
    onClassSelected: (dexPath: String, className: String) -> Unit
) {
    val sorted = remember(recentClasses, sortOrder) {
        when (sortOrder) {
            RecentSortOrder.TIME -> recentClasses.sortedByDescending { it.openTime }
            RecentSortOrder.NAME -> recentClasses.sortedBy { className ->
                val simpleName = className.className
                    .removePrefix("L").removeSuffix(";").substringAfterLast('/')
                simpleName
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BasicText(
                text = "Recent",
                style = OinkTheme.textStyles.label.copy(fontWeight = FontWeight.SemiBold).copy(color = LocalContentColor.current)
            )
            Spacer(modifier = Modifier.weight(1f))
            FilterChip(
                selected = sortOrder == RecentSortOrder.TIME,
                onClick = { onSortOrderChanged(RecentSortOrder.TIME) },
                label = { BasicText(
                    text = "Time",
                    style = OinkTheme.textStyles.micro.copy(color = LocalContentColor.current)
                ) }
            )
            FilterChip(
                selected = sortOrder == RecentSortOrder.NAME,
                onClick = { onSortOrderChanged(RecentSortOrder.NAME) },
                label = { BasicText(
                    text = "Name",
                    style = OinkTheme.textStyles.micro.copy(color = LocalContentColor.current)
                ) }
            )
            if (recentClasses.isNotEmpty()) {
                IconButton(onClick = onClearAll, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = "Clear all",
                        tint = OinkTheme.colors.text2,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        HorizontalDivider()

        if (sorted.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = OinkTheme.colors.text2.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    BasicText(
                        text = "No recently opened classes",
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(sorted, key = { "${it.dexPath}:${it.className}" }) { entry ->
                    RecentClassRow(
                        entry = entry,
                        onClick = { onClassSelected(entry.dexPath, entry.className) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentClassRow(
    entry: RecentClassEntry,
    onClick: () -> Unit
) {
    val fullName = entry.className
    val simpleName = fullName
        .removePrefix("L").removeSuffix(";").substringAfterLast('/')
    val packageName = fullName
        .removePrefix("L").removeSuffix(";").replace('/', '.')
        .substringBeforeLast('.', missingDelimiterValue = "")
    val dexFileName = entry.dexPath
        .substringAfterLast('/')
        .substringAfterLast('\\')

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Description,
            contentDescription = null,
            tint = OinkTheme.colors.accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = "$simpleName.class",
                style = OinkTheme.textStyles.body.copy(fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
            )

            if (packageName.isNotBlank()) {
                BasicText(
                    text = packageName,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (dexFileName.isNotBlank()) {
                    BasicText(
                        text = dexFileName,
                        style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.line2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        text = " · ",
                        style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.line2)
                    )
                }
                BasicText(
                    text = formatRelativeTime(entry.openTime),
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.line2)
                )
            }
        }
    }
}

private fun formatRelativeTime(timestamp: Long): String {
    val now = currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60_000 -> "just now"
        diff < 3600_000 -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3600_000}h ago"
        diff < 604_800_000 -> "${diff / 86_400_000}d ago"
        else -> "${diff / 604_800_000}w ago"
    }
}
