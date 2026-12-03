package zhiqiu.app.fileobservers.ui.screen.ai.components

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
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.NavigationDrawerItem
import zhiqiu.app.fileobservers.ui.m3.Text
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
            title = { Text("删除对话") },
            text = {
                Text("确定删除选中的 ${selectedIds.size} 个对话吗？此操作不可恢复。")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteConversations(selectedIds.toList())
                    selectedIds = emptySet()
                    isSelectionMode = false
                    showDeleteConfirm = false
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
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
            Text(
                text = if (isSelectionMode) "已选 ${selectedIds.size} 项" else "对话列表",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (isSelectionMode) {
                TextButton(
                    onClick = {
                        isSelectionMode = false
                        selectedIds = emptySet()
                    }
                ) { Text("取消") }
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = selectedIds.isNotEmpty()
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            } else {
                if (sortedConversations.isNotEmpty()) {
                    TextButton(onClick = { isSelectionMode = true }) { Text("选择") }
                }
                IconButton(onClick = onNewConversation) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "新建对话",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (sortedConversations.isEmpty()) {
            Text(
                text = "暂无对话，点击 + 新建",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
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
                                Text(
                                    text = conversation.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${conversation.messages.size} 条消息",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
