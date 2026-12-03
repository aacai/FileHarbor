package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.InsertDriveFile
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.IconButtonDefaults
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextFieldDefaults
import zhiqiu.app.fileobservers.ui.m3.Surface
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_chat_attach_file
import fileobserverskm.shared.generated.resources.lan_chat_input_placeholder
import fileobserverskm.shared.generated.resources.lan_chat_offline
import fileobserverskm.shared.generated.resources.lan_transfer_send
import fileobserverskm.shared.generated.resources.lan_transfer_send_files

/**
 * 局域网聊天底部输入栏（胶囊风格：圆角外框 + 无边框输入框 + 圆形发送按钮）。
 * 无文本时尾部显示麦克风（点按录音），录音中显示录音条（取消 / 发送）。
 */
@Composable
fun LanChatInputBar(
    text: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    attachPanelOpen: Boolean,
    onToggleAttachPanel: () -> Unit,
    onPickFile: () -> Unit,
    enabled: Boolean,
    isRecording: Boolean = false,
    recordSeconds: Int = 0,
    onStartVoice: () -> Unit = {},
    onSendVoice: () -> Unit = {},
    onCancelVoice: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val keyboardVisible = WindowInsets.ime.getBottom(density) > 0
    val showPanel = attachPanelOpen && !keyboardVisible
    val hasText = text.text.trim().isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
    ) {
        AnimatedVisibility(
            visible = showPanel && !isRecording,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            AttachExtensionPanel(
                onPickFile = onPickFile,
                enabled = enabled
            )
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(
                1.dp,
                colors.outlineVariant.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (isRecording) {
                RecordingBar(seconds = recordSeconds, onCancel = onCancelVoice, onSend = onSendVoice)
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (!attachPanelOpen) focusManager.clearFocus()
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

                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            onTextChange(it)
                            if (it.text.isNotEmpty() && attachPanelOpen) onToggleAttachPanel()
                        },
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .height(IntrinsicSize.Min)
                            .onPreviewKeyEvent { event ->
                                // 仅在文本框「内部处理之前」拦截 Enter，返回 true 才能阻止其插入换行。
                                // 若为 IME 组词态（composition != null），Enter 用于确认候选词，必须放行。
                                if (event.key == Key.Enter && event.type == KeyEventType.KeyDown) {
                                    if (!event.isShiftPressed && text.composition == null) {
                                        if (text.text.trim().isNotEmpty()) onSend()
                                        true
                                    } else {
                                        false
                                    }
                                } else {
                                    false
                                }
                            },
                        placeholder = {
                            Text(
                                text = if (enabled) {
                                    stringResource(Res.string.lan_chat_input_placeholder)
                                } else {
                                    stringResource(Res.string.lan_chat_offline)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            disabledBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            cursorColor = LanPrimary,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        maxLines = 5,
                        minLines = 1,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = { if (text.text.trim().isNotEmpty()) onSend() }
                        )
                    )

                    if (hasText) {
                        IconButton(
                            onClick = onSend,
                            enabled = enabled,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = LanPrimary,
                                contentColor = Color.White,
                                disabledContainerColor = colors.surfaceVariant,
                                disabledContentColor = colors.onSurfaceVariant
                            ),
                            modifier = Modifier.size(40.dp).clip(CircleShape)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(Res.string.lan_transfer_send),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onStartVoice,
                            enabled = enabled,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = "录音",
                                tint = if (enabled) colors.onSurfaceVariant else colors.onSurface.copy(alpha = 0.3f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordingBar(
    seconds: Int,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onCancel, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Close, contentDescription = "取消", tint = colors.onSurfaceVariant)
        }
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier.size(9.dp).clip(CircleShape).background(colors.error)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "录音中  " + formatSeconds(seconds),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface
            )
        }
        IconButton(
            onClick = onSend,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = LanPrimary,
                contentColor = Color.White
            ),
            modifier = Modifier.size(40.dp).clip(CircleShape)
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "发送", modifier = Modifier.size(20.dp))
        }
    }
}

private fun formatSeconds(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return (if (m < 10) "0$m" else "$m") + ":" + (if (s < 10) "0$s" else "$s")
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
            .background(colors.surface)
            .padding(bottom = 8.dp)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            item {
                AttachAction(
                    icon = Icons.Default.InsertDriveFile,
                    label = stringResource(Res.string.lan_chat_attach_file),
                    enabled = enabled,
                    onClick = onPickFile
                )
            }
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
            border = BorderStroke(
                1.dp,
                colors.outlineVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.size(60.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) LanPrimary else colors.onSurface.copy(alpha = 0.35f),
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
