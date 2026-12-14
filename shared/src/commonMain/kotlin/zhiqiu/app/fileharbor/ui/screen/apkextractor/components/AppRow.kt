package zhiqiu.app.fileharbor.ui.screen.apkextractor.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Android
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.app.fileharbor.InstalledAppInfo
import zhiqiu.app.fileharbor.core.util.formatFileSize
import zhiqiu.app.fileharbor.ui.basic.Surface
import zhiqiu.app.fileharbor.ui.m3.Icon

@Composable
fun AppRow(
    app: InstalledAppInfo,
    iconFlow: StateFlow<Map<String, ImageBitmap>>,
    onRequestIcon: (String) -> Unit,
    onClick: () -> Unit
) {
    val iconForPackage = remember(app.packageName) {
        iconFlow.map { icons -> icons[app.packageName] }.distinctUntilChanged()
    }
    val icon by iconForPackage.collectAsState(initial = null)

    LaunchedEffect(app.packageName) { onRequestIcon(app.packageName) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = OinkTheme.colors.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = OinkMetrics.RowMinHeight)
                .padding(horizontal = OinkMetrics.Space3, vertical = OinkMetrics.Space2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (val bitmap = app.icon ?: icon) {
                null -> Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(OinkTheme.colors.well),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Android,
                        contentDescription = null,
                        tint = OinkTheme.colors.text2
                    )
                }
                else -> Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
            }

            Spacer(modifier = Modifier.width(OinkMetrics.Space3))

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = app.appName,
                    style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    text = app.packageName,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildList {
                    if (app.versionName.isNotBlank()) add("v${app.versionName}")
                    if (app.fileSize > 0) add(app.fileSize.formatFileSize())
                }.joinToString(" · ")
                if (meta.isNotBlank()) {
                    BasicText(
                        text = meta,
                        style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text3),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(OinkMetrics.Space2))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = OinkTheme.colors.text3
            )
        }
    }
}
