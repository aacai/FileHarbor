package zhiqiu.app.fileobservers.ui.screen.ai.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp

@Composable
fun ChatInputBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    isLoading: Boolean,
    isSearching: Boolean = false,
    webSearchEnabled: Boolean = false,
    onToggleWebSearch: () -> Unit = {},
    isOptimizingPrompt: Boolean = false,
    onOptimizePrompt: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { if (!isOptimizingPrompt) onInputChange(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.key == Key.Enter && !keyEvent.isShiftPressed) {
                            if (keyEvent.type == KeyEventType.KeyUp && inputText.isNotBlank() && !isLoading && !isOptimizingPrompt) {
                                onSend()
                            }
                            true
                        } else {
                            false
                        }
                    },
                placeholder = {
                    Text(
                        text = when {
                            isOptimizingPrompt -> "正在优化提示词..."
                            isSearching -> "正在联网搜索..."
                            webSearchEnabled -> "联网搜索已开启..."
                            else -> "给 AI 助手发送消息..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = if (webSearchEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                leadingIcon = {
                    IconButton(
                        onClick = onToggleWebSearch,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = "联网搜索",
                            modifier = Modifier.size(20.dp),
                            tint = if (webSearchEnabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                },
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OptimizeButton(
                            enabled = inputText.isNotBlank() && !isLoading && !isOptimizingPrompt,
                            isOptimizing = isOptimizingPrompt,
                            onClick = onOptimizePrompt
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        SendButton(
                            enabled = inputText.isNotBlank() && !isLoading && !isOptimizingPrompt,
                            isLoading = isLoading,
                            onClick = onSend
                        )
                    }
                },
                maxLines = 6,
                minLines = 1
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun OptimizeButton(
    enabled: Boolean,
    isOptimizing: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (enabled || isOptimizing) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (enabled || isOptimizing) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier
            .padding(end = 2.dp)
            .size(36.dp)
            .clip(CircleShape)
    ) {
        if (isOptimizing) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
        } else {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = "优化提示词",
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SendButton(
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier
            .padding(end = 4.dp)
            .size(36.dp)
            .clip(CircleShape)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = "发送",
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
