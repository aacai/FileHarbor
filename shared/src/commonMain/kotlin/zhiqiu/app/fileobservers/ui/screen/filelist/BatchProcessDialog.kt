package zhiqiu.app.fileobservers.ui.screen.filelist
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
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
                state?.running == true -> TextButton(onClick = { viewModel.cancelBatchProcess() }) { BasicText(
                    text = "取消",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) }
                state?.done == true -> TextButton(onClick = {
                    viewModel.clearBatchProcessState()
                    onDismiss()
                }) { BasicText(
                    text = "完成",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) }
                else -> TextButton(onClick = {
                    viewModel.startBatchProcess(panelIndex, mode, conflict, useMove, customDir.ifBlank { null })
                }) { BasicText(
                    text = "开始",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { BasicText(
            text = "关闭",
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) } },
        title = { BasicText(
            text = "批量处理",
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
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
                        BasicText(
                            text = "进度：${s.processed} / ${s.total}",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        if (s.done) {
                            val sum: BatchSummary? = s.summary
                            if (sum != null) {
                                val cancelText = if (sum.cancelled) "（已取消）" else ""
                                BasicText(
                                    text = "成功：${sum.succeeded}　失败：${sum.failed}$cancelText",
                                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                )
                            }
                        }
                    }
                } else {
                    BasicText(
                        text = "输出目标",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                    listOf(
                        OutputMode.OTHER_PANEL to "对侧面板目录",
                        OutputMode.CURRENT_DIR to "当前目录",
                        OutputMode.CUSTOM to "自定义目录",
                    ).forEach { (m, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = mode == m, onClick = { mode = m })
                            BasicText(
                                text = label,
                                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                            )
                        }
                    }
                    if (mode == OutputMode.CUSTOM) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customDir,
                            onValueChange = { customDir = it },
                            label = { BasicText(
                                text = "目标目录路径",
                                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                            ) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    BasicText(
                        text = "冲突策略",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    )
                    listOf(
                        ConflictStrategy.SKIP to "跳过",
                        ConflictStrategy.OVERWRITE to "覆盖",
                        ConflictStrategy.RENAME to "重命名（防冲突）",
                    ).forEach { (c, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = conflict == c, onClick = { conflict = c })
                            BasicText(
                                text = label,
                                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !useMove, onClick = { useMove = false })
                        BasicText(
                            text = "复制",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        )
                        Spacer(Modifier.width(16.dp))
                        RadioButton(selected = useMove, onClick = { useMove = true })
                        BasicText(
                            text = "移动",
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        )
                    }
                }
            }
        },
    )
}
