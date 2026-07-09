package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_transfer_send_files

/**
 * 局域网聊天底部输入栏（微信风格：一行输入 + 下方扩展面板）。
 * 
 * 改进点：
 * 1. 使用不透明背景色避免视觉问题
 * 2. 扩展面板使用平滑动画过渡
 * 3. 改进 IME 适配，确保键盘弹出时正确上移
 * 4. 优化间距和视觉层次
 */
@Composable
fun LanChatInputBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    attachPanelOpen: Boolean,
    onToggleAttachPanel: () -> Unit,
    onPickFile: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val keyboardVisible = WindowInsets.ime.getBottom(density) > 0
    val showPanel = attachPanelOpen && !keyboardVisible
    val hasText = text.trim().isNotEmpty()

    // 使用不透明背景色
    val barBg = colors.surface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(barBg)
    ) {
        // 顶部分隔线
        HorizontalDivider(
            thickness = 0.5.dp,
            color = colors.outlineVariant
        )

        // 输入行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 左侧「+」按钮：展开附件面板时旋转 45°
            IconButton(
                onClick = {
                    if (!attachPanelOpen) {
                        focusManager.clearFocus()
                    }
                    onToggleAttachPanel()
                },
                enabled = enabled,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.lan_transfer_send_files),
                    tint = if (enabled) colors.onSurfaceVariant else colors.onSurface.copy(alpha = 0.3f),
                    modifier = Modifier
                        .size(26.dp)
                        .rotate(if (showPanel) 45f else 0f)
                )
            }

            // 中间输入框
            OutlinedTextField(
                value = text,
                onValueChange = {
                    onTextChange(it)
                    if (it.isNotEmpty() && attachPanelOpen) {
                        onToggleAttachPanel()
                    }
                },
                enabled = enabled,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = if (enabled) "输入消息..." else "设备离线",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outlineVariant,
                    disabledBorderColor = colors.outlineVariant.copy(alpha = 0.5f),
                    focusedContainerColor = colors.surfaceVariant.copy(alpha = 0.3f),
                    unfocusedContainerColor = colors.surfaceVariant.copy(alpha = 0.3f),
                    disabledContainerColor = colors.surfaceVariant.copy(alpha = 0.2f),
                    cursorColor = colors.primary,
                    focusedTextColor = colors.onSurface,
                    unfocusedTextColor = colors.onSurface
                ),
                textStyle = MaterialTheme.typography.bodyLarge,
                maxLines = 5,
                minLines = 1
            )

            // 发送按钮（有文字时显示）
            if (hasText) {
                IconButton(
                    onClick = onSend,
                    enabled = enabled,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                        disabledContainerColor = colors.surfaceVariant,
                        disabledContentColor = colors.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "发送",
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(40.dp))
            }
        }

        // 扩展面板（带动画）
        AnimatedVisibility(
            visible = showPanel,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            AttachExtensionPanel(
                onPickFile = onPickFile,
                enabled = enabled
            )
        }
    }
}

@Composable
private fun AttachExtensionPanel(
    onPickFile: () -> Unit,
    enabled: Boolean
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceVariant.copy(alpha = 0.2f))
            .padding(top = 8.dp, bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            AttachAction(
                icon = Icons.Default.InsertDriveFile,
                label = "文件",
                enabled = enabled,
                onClick = onPickFile
            )
        }
    }
}

@Composable
private fun AttachAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.size(60.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) colors.primary else colors.onSurface.copy(alpha = 0.35f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.5f)
        )
    }
}
