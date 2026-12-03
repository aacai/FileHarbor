package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import zhiqiu.app.fileobservers.ui.m3.AlertDialog
import zhiqiu.app.fileobservers.ui.m3.LinearProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.RadioButton
import zhiqiu.app.fileobservers.ui.m3.Text
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.core.batch.BatchSummary
import zhiqiu.app.fileobservers.core.batch.ConflictStrategy
import zhiqiu.app.fileobservers.core.batch.OutputMode

/**
 * 通用批量处理对话框：基于 core.batch 框架，支持
 * - 输出目标：对侧面板目录 / 当前目录 / 自定义目录
 * - 冲突策略：跳过 / 覆盖 / 重命名（防冲突）
 * - 操作：复制 / 移动
 * 并显示进度与结果。不含任何解密/DRM 逻辑。
 */
@Composable
fun BatchProcessDialog(
    viewModel: FileManagerViewModel,
    panelIndex: Int,
    onDismiss: () -> Unit,
) {
    val state by viewModel.batchProcessState.collectAsState()
    var mode by remember { mutableStateOf(OutputMode.OTHER_PANEL) }
    var conflict by remember { mutableStateOf(ConflictStrategy.RENAME) }
    var useMove by remember { mutableStateOf(false) }
    var customDir by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            when {
                state?.running == true -> TextButton(onClick = { viewModel.cancelBatchProcess() }) { Text("取消") }
                state?.done == true -> TextButton(onClick = {
                    viewModel.clearBatchProcessState()
                    onDismiss()
                }) { Text("完成") }
                else -> TextButton(onClick = {
                    viewModel.startBatchProcess(panelIndex, mode, conflict, useMove, customDir.ifBlank { null })
                }) { Text("开始") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
        title = { Text("批量处理") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                if (state?.running == true || state?.done == true) {
                    val s = state
                    if (s != null) {
                        Text("进度：${s.processed} / ${s.total}")
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        if (s.done) {
                            val sum: BatchSummary? = s.summary
                            if (sum != null) {
                                val cancelText = if (sum.cancelled) "（已取消）" else ""
                                Text("成功：${sum.succeeded}　失败：${sum.failed}$cancelText")
                            }
                        }
                    }
                } else {
                    Text("输出目标")
                    listOf(
                        OutputMode.OTHER_PANEL to "对侧面板目录",
                        OutputMode.CURRENT_DIR to "当前目录",
                        OutputMode.CUSTOM to "自定义目录",
                    ).forEach { (m, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = mode == m, onClick = { mode = m })
                            Text(label)
                        }
                    }
                    if (mode == OutputMode.CUSTOM) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customDir,
                            onValueChange = { customDir = it },
                            label = { Text("目标目录路径") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("冲突策略")
                    listOf(
                        ConflictStrategy.SKIP to "跳过",
                        ConflictStrategy.OVERWRITE to "覆盖",
                        ConflictStrategy.RENAME to "重命名（防冲突）",
                    ).forEach { (c, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = conflict == c, onClick = { conflict = c })
                            Text(label)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !useMove, onClick = { useMove = false })
                        Text("复制")
                        Spacer(Modifier.width(16.dp))
                        RadioButton(selected = useMove, onClick = { useMove = true })
                        Text("移动")
                    }
                }
            }
        },
    )
}
