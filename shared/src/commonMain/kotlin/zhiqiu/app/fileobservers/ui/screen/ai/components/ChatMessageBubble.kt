package zhiqiu.app.fileobservers.ui.screen.ai.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import zhiqiu.app.fileobservers.ui.m3.Markdown
import zhiqiu.app.fileobservers.ui.m3.markdownTypography
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.ai_chat_thinking
import fileobserverskm.shared.generated.resources.ai_chat_sending
import fileobserverskm.shared.generated.resources.ai_chat_copy
import fileobserverskm.shared.generated.resources.ai_chat_copied
import fileobserverskm.shared.generated.resources.ai_chat_read_aloud
import fileobserverskm.shared.generated.resources.ai_chat_regenerate
import fileobserverskm.shared.generated.resources.ai_chat_helpful
import fileobserverskm.shared.generated.resources.ai_chat_not_helpful
import fileobserverskm.shared.generated.resources.ai_chat_delete_message
import fileobserverskm.shared.generated.resources.image_picker_user_image
import fileobserverskm.shared.generated.resources.image_picker_ai_image
import fileobserverskm.shared.generated.resources.image_picker_generating_image
import zhiqiu.app.fileobservers.ui.screen.ai.components.SearchDebugPanel
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiMessage
import zhiqiu.app.fileobservers.ui.screen.ai.model.AiRole

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatMessageBubble(
    message: AiMessage,
    onRegenerate: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onReadAloud: ((String) -> Unit)? = null,
    ttsModels: List<zhiqiu.app.fileobservers.ui.screen.ai.AiModelConfig> = emptyList(),
    selectedTtsModel: String? = null,
    onSelectTtsModel: ((zhiqiu.app.fileobservers.ui.screen.ai.AiModelConfig) -> Unit)? = null,
    debugModeEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isUser = message.role == AiRole.USER
    val isSystem = message.role == AiRole.SYSTEM
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    if (isSystem) {
        if (message.content.startsWith("[联网搜索结果]")) {
            if (debugModeEnabled && !message.searchResults.isNullOrEmpty()) {
                SearchDebugPanel(
                    query = message.searchQuery ?: "",
                    results = message.searchResults,
                    modifier = modifier
                )
            }
            return
        }
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OinkTheme.colors.accentTint.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicText(
                    text = message.content,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accentText)
                )
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        if (isUser) {
            // 用户消息：右对齐气泡
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    // 显示用户发送的图片
                    if (message.images.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            message.images.forEach { imageUrl ->
                                Box(
                                    modifier = Modifier
                                        .size(120.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(OinkTheme.colors.accentSoft)
                                ) {
                                    AsyncImage(
                                        model = imageUrl,
                                        contentDescription = "用户发送的图片",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    
                    // 显示文本内容
                    if (message.content.isNotEmpty() || message.isStreaming) {
                        Box(
                            modifier = Modifier
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = 18.dp,
                                        bottomEnd = 4.dp
                                    )
                                )
                                .background(OinkTheme.colors.accent)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            if (message.content.isEmpty() && message.isStreaming) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = OinkTheme.colors.onAccent
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    BasicText(
                                        text = stringResource(Res.string.ai_chat_sending),
                                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.onAccent)
                                    )
                                }
                            } else {
                                SelectionContainer {
                                    BasicText(
                                        text = message.content,
                                        style = OinkTheme.textStyles.body.copy(lineHeight = 22.sp).copy(color = OinkTheme.colors.onAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (!message.isStreaming && (message.content.isNotEmpty() || message.images.isNotEmpty()) && onDelete != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    ActionButton(
                        icon = Icons.Default.Delete,
                        description = "删除",
                        onClick = onDelete
                    )
                }
            }
        } else {
            // AI 消息：左对齐头像 + 文本
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Top
            ) {
                // 渐变 AI 头像
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF6CA8FF), Color(0xFF9B6BFF))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.SmartToy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.size(10.dp))

                Column {
                    // 显示 AI 生成的图片
                    if (message.images.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            message.images.forEach { imageUrl ->
                                Box(
                                    modifier = Modifier
                                        .size(200.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(OinkTheme.colors.well)
                                ) {
                                    AsyncImage(
                                        model = imageUrl,
                                        contentDescription = "AI 生成的图片",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }

                    if (message.content.isEmpty() && message.isStreaming) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(OinkTheme.colors.well.copy(alpha = 0.5f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            BasicText(
                                text = stringResource(Res.string.ai_chat_thinking),
                                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
                            )
                        }
                    } else if (message.content.isNotEmpty()) {
                        val typography = markdownTypography(
                            h1 = OinkTheme.textStyles.h2.copy(
                                fontWeight = FontWeight.Bold,
                                color = OinkTheme.colors.text
                            ),
                            h2 = OinkTheme.textStyles.h3.copy(
                                fontWeight = FontWeight.Bold,
                                color = OinkTheme.colors.text
                            ),
                            h3 = OinkTheme.textStyles.h4.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = OinkTheme.colors.text
                            ),
                            text = OinkTheme.textStyles.bodyLarge.copy(
                                lineHeight = 24.sp,
                                color = OinkTheme.colors.text
                            ),
                            code = OinkTheme.textStyles.body.copy(
                                color = OinkTheme.colors.text
                            ),
                            paragraph = OinkTheme.textStyles.bodyLarge.copy(
                                lineHeight = 24.sp,
                                color = OinkTheme.colors.text
                            ),
                            quote = OinkTheme.textStyles.bodyLarge.copy(
                                color = OinkTheme.colors.text2
                            )
                        )
                        SelectionContainer {
                            Markdown(
                                content = message.content,
                                typography = typography
                            )
                        }
                    }

                    // 操作按钮（AI 完成回复后）
                    if ((message.content.isNotEmpty() || message.images.isNotEmpty()) && !message.isStreaming) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (message.content.isNotEmpty()) {
                                ActionButton(
                                    icon = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    description = if (copied) stringResource(Res.string.ai_chat_copied) else stringResource(Res.string.ai_chat_copy),
                                    tint = if (copied) OinkTheme.colors.accent
                                    else OinkTheme.colors.text2,
                                    onClick = {
                                        if (!copied) {
                                            clipboardManager.setText(AnnotatedString(message.content))
                                            copied = true
                                        }
                                    }
                                )
                            }
                            if (onReadAloud != null && message.content.isNotEmpty()) {
                                var ttsMenuExpanded by remember { mutableStateOf(false) }
                                Box {
                                    ActionButton(
                                        icon = Icons.Default.VolumeUp,
                                        description = stringResource(Res.string.ai_chat_read_aloud),
                                        onClick = { onReadAloud(message.content) },
                                        onLongClick = { ttsMenuExpanded = true }
                                    )
                                    LiquidGlassDropdownMenu(
                                        expanded = ttsMenuExpanded,
                                        onDismissRequest = { ttsMenuExpanded = false }
                                    ) {
                                        ttsModels.forEach { model ->
                                            val shortName = model.modelName
                                                .removePrefix("@cf/")
                                                .let { if (it.length > 30) it.take(30) + "…" else it }
                                            LiquidGlassDropdownMenuItem(
                                                text = {
                                                    Column {
                                                        BasicText(
                                                            text = shortName,
                                                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                                                        )
                                                        BasicText(
                                                            text = model.providerName,
                                                            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    onSelectTtsModel?.invoke(model)
                                                    ttsMenuExpanded = false
                                                    onReadAloud(message.content)
                                                },
                                                leadingIcon = if (model.modelName == selectedTtsModel) {
                                                    {
                                                        Icon(
                                                            Icons.Default.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                            tint = OinkTheme.colors.accent
                                                        )
                                                    }
                                                } else null
                                            )
                                        }
                                    }
                                }
                            }
                            if (onRegenerate != null) {
                                ActionButton(
                                    icon = Icons.Default.Refresh,
                                    description = stringResource(Res.string.ai_chat_regenerate),
                                    onClick = { onRegenerate() }
                                )
                            }
                            ActionButton(
                                icon = Icons.Outlined.ThumbUp,
                                description = stringResource(Res.string.ai_chat_helpful),
                                onClick = { }
                            )
                            ActionButton(
                                icon = Icons.Outlined.ThumbDown,
                                description = stringResource(Res.string.ai_chat_not_helpful),
                                onClick = { }
                            )
                            if (onDelete != null) {
                                ActionButton(
                                    icon = Icons.Default.Delete,
                                    description = stringResource(Res.string.ai_chat_delete_message),
                                    onClick = onDelete
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color = OinkTheme.colors.text2,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(28.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(15.dp),
            tint = tint
        )
    }
}
