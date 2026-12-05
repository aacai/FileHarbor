package zhiqiu.app.fileobservers.ui.screen.ai.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import zhiqiu.app.fileobservers.ui.m3.AlertDialog
import zhiqiu.app.fileobservers.ui.m3.Checkbox
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.NavigationDrawerItem
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiConversation

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationList(
    conversations: List<AiConversation>,
    currentConversationId: String?,
    onSelectConversation: (String) -> Unit,
    onDeleteConversations: (List<String>) -> Unit,
    onNewConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val sortedConversations = remember(conversations) {
        conversations.sortedByDescending { it.updatedAt }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { BasicText(
                text = "删除对话",
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            ) },
            text = {
                BasicText(
                    text = "确定删除选中的 ${selectedIds.size} 个对话吗？此操作不可恢复。",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteConversations(selectedIds.toList())
                    selectedIds = emptySet()
                    isSelectionMode = false
                    showDeleteConfirm = false
                }) {
                    BasicText(
                        text = "删除",
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { BasicText(
                    text = "取消",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) }
            }
        )
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = if (isSelectionMode) "已选 ${selectedIds.size} 项" else "对话列表",
                modifier = Modifier.weight(1f),
                style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text2)
            )
            if (isSelectionMode) {
                TextButton(
                    onClick = {
                        isSelectionMode = false
                        selectedIds = emptySet()
                    }
                ) { BasicText(
                    text = "取消",
                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                ) }
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = selectedIds.isNotEmpty()
                ) {
                    BasicText(
                        text = "删除",
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)
                    )
                }
            } else {
                if (sortedConversations.isNotEmpty()) {
                    TextButton(onClick = { isSelectionMode = true }) { BasicText(
                        text = "选择",
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) }
                }
                IconButton(onClick = onNewConversation) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "新建对话",
                        tint = OinkTheme.colors.accent
                    )
                }
            }
        }

        if (sortedConversations.isEmpty()) {
            BasicText(
                text = "暂无对话，点击 + 新建",
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
            )
        } else {
            sortedConversations.forEach { conversation ->
                val selected = conversation.id in selectedIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                if (isSelectionMode) {
                                    selectedIds = if (selected) {
                                        selectedIds - conversation.id
                                    } else {
                                        selectedIds + conversation.id
                                    }
                                } else {
                                    onSelectConversation(conversation.id)
                                }
                            },
                            onLongClick = {
                                if (!isSelectionMode) {
                                    isSelectionMode = true
                                    selectedIds = setOf(conversation.id)
                                }
                            }
                        )
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelectionMode) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) {
                                    selectedIds + conversation.id
                                } else {
                                    selectedIds - conversation.id
                                }
                            }
                        )
                    }
                    NavigationDrawerItem(
                        icon = {
                            Icon(Icons.Default.Chat, contentDescription = null)
                        },
                        label = {
                            Column {
                                BasicText(
                                    text = conversation.title,
                                    style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                BasicText(
                                    text = "${conversation.messages.size} 条消息",
                                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                                )
                            }
                        },
                        selected = !isSelectionMode && conversation.id == currentConversationId,
                        onClick = {
                            if (isSelectionMode) {
                                selectedIds = if (selected) {
                                    selectedIds - conversation.id
                                } else {
                                    selectedIds + conversation.id
                                }
                            } else {
                                onSelectConversation(conversation.id)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
