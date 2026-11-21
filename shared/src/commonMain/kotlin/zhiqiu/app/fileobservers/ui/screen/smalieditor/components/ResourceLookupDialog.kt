package zhiqiu.app.fileobservers.ui.screen.smalieditor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.core.util.ResourceInfo
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle

@Composable
fun ResourceLookupDialog(
    onDismiss: () -> Unit,
    onSearch: (String) -> List<ResourceInfo>,
    onLookupId: (String) -> ResourceInfo?
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ResourceInfo>>(emptyList()) }

    fun doSearch(q: String) {
        if (q.isBlank()) {
            results = emptyList()
            return
        }
        val trimmed = q.trim()
        if (trimmed.startsWith("0x", ignoreCase = true) || trimmed.all { it.isDigit() }) {
            val info = onLookupId(trimmed)
            if (info != null) {
                results = listOf(info)
                return
            }
        }
        results = onSearch(trimmed)
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle("资源 ID 查询") },
        buttons = {
            DialogTextButton(label = "关闭", onClick = onDismiss)
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    doSearch(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("输入 0x7f... 或资源名", fontSize = 13.sp) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            )

            if (results.isEmpty() && query.isNotBlank()) {
                Text(
                    "未找到匹配资源",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            if (results.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(results, key = { it.resourceId }) { info ->
                        ResourceInfoItem(info)
                        if (results.last() != info) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceInfoItem(info: ResourceInfo) {
    SelectionContainer {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = info.qualifiedName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = info.hexId,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (info.value.isNotBlank()) {
                Text(
                    text = info.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
