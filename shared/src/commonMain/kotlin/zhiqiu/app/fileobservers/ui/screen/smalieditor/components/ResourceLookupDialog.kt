package zhiqiu.app.fileobservers.ui.screen.smalieditor.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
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
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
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
                placeholder = { BasicText(
                    text = "输入 0x7f... 或资源名",
                    style = OinkTheme.textStyles.body.copy(fontSize = 13.sp).copy(color = LocalContentColor.current)
                ) },
                singleLine = true,
                textStyle = OinkTheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace)
            )

            if (results.isEmpty() && query.isNotBlank()) {
                BasicText(
                    text = "未找到匹配资源",
                    modifier = Modifier.padding(top = 12.dp),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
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
                BasicText(
                    text = info.qualifiedName,
                    style = OinkTheme.textStyles.caption.copy(
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace
                    ).copy(color = OinkTheme.colors.accent)
                )
                BasicText(
                    text = info.hexId,
                    style = OinkTheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace).copy(color = OinkTheme.colors.text2)
                )
            }
            if (info.value.isNotBlank()) {
                BasicText(
                    text = info.value,
                    modifier = Modifier.padding(top = 2.dp),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text),
                    maxLines = 3
                )
            }
        }
    }
}
