package zhiqiu.app.fileobservers.ui.screen.ai.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.OpenInNew
import zhiqiu.app.fileobservers.ui.m3.AlertDialog
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.basic.Surface
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.NewsUtil
import zhiqiu.app.fileobservers.ui.screen.ai.model.WebSearchResultItem

@Composable
fun SearchDebugPanel(
    query: String,
    results: List<WebSearchResultItem>,
    modifier: Modifier = Modifier
) {
    var selectedItem by remember { mutableStateOf<WebSearchResultItem?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = OinkTheme.colors.well.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.BugReport,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = OinkTheme.colors.text
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    BasicText(
                        text = "调试 · 联网搜索",
                        style = OinkTheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold).copy(color = OinkTheme.colors.text)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                BasicText(
                    text = "关键词：$query",
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text)
                )
                BasicText(
                    text = "共 ${results.size} 条结果，点击查看详情",
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text.copy(alpha = 0.75f))
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = OinkTheme.colors.line2.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(8.dp))
                results.forEachIndexed { index, item ->
                    SearchResultRow(
                        index = index + 1,
                        item = item,
                        onClick = { selectedItem = item }
                    )
                    if (index < results.lastIndex) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        SearchResultDetailDialog(
            item = item,
            onDismiss = { selectedItem = null }
        )
    }
}

@Composable
private fun SearchResultRow(
    index: Int,
    item: WebSearchResultItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = OinkTheme.colors.surface.copy(alpha = 0.65f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "$index. ${item.title}",
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.caption.copy(fontWeight = FontWeight.Medium).copy(color = OinkTheme.colors.text),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.source.isNotBlank()) {
                    BasicText(
                        text = item.source,
                        modifier = Modifier.padding(start = 6.dp),
                        style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.accent)
                    )
                }
            }
            if (item.snippet.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = item.snippet,
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SearchResultDetailDialog(
    item: WebSearchResultItem,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var preview by remember(item.url) { mutableStateOf<String?>(null) }
    var loading by remember(item.url) { mutableStateOf(true) }
    var error by remember(item.url) { mutableStateOf<String?>(null) }

    LaunchedEffect(item.url) {
        loading = true
        error = null
        preview = null
        try {
            val text = withContext(Dispatchers.IO) {
                NewsUtil.fetchPagePreview(item.url)
            }
            if (text.isBlank()) {
                error = "未能提取页面正文"
            } else {
                preview = text
            }
        } catch (e: Exception) {
            error = e.message ?: "加载失败"
        } finally {
            loading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            BasicText(
                text = item.title,
                style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                BasicText(
                    text = item.url,
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.accent)
                )
                if (item.snippet.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    BasicText(
                        text = "搜索摘要",
                        style = OinkTheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold).copy(color = LocalContentColor.current)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    BasicText(
                        text = item.snippet,
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                BasicText(
                    text = "页面预览",
                    style = OinkTheme.textStyles.caption.copy(fontWeight = FontWeight.SemiBold).copy(color = LocalContentColor.current)
                )
                Spacer(modifier = Modifier.height(6.dp))
                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.size(8.dp))
                        BasicText(
                            text = "正在抓取页面内容...",
                            style = OinkTheme.textStyles.caption.copy(color = LocalContentColor.current)
                        )
                    }
                    error != null -> BasicText(
                        text = error!!,
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                    )
                    preview != null -> BasicText(
                        text = preview!!,
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                try {
                    uriHandler.openUri(item.url)
                } catch (_: Exception) { }
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    BasicText(
                        text = "浏览器打开",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { BasicText(
                text = "关闭",
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            ) }
        }
    )
}
