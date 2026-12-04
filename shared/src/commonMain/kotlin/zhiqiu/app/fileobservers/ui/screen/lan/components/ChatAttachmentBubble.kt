package zhiqiu.app.fileobservers.ui.screen.lan.components
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.LinearProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.core.util.formatSpeed
import zhiqiu.app.fileobservers.domain.model.AttachmentKind
import zhiqiu.app.fileobservers.domain.model.MessageAttachment
import java.io.File

/**
 * 附件气泡：根据 [MessageAttachment.kind] 渲染 图片/语音/音频/文件 四种样式，并叠加传输进度。
 *
 * @param percent 进度百分比：-1=失败，100=完成，其余=进行中
 */
@Composable
fun AttachmentBubble(
    attachment: MessageAttachment,
    outgoing: Boolean,
    percent: Int,
    speed: Long,
    controller: ChatMediaController,
    onOpenImage: (String) -> Unit,
    onOpenFile: (String) -> Unit
) {
    val transferring = percent in 0..99
    val failed = percent == -1
    when (attachment.kind) {
        AttachmentKind.IMAGE -> ImageBubble(attachment, outgoing, transferring, failed, percent, onOpenImage)
        AttachmentKind.VOICE -> VoiceBubble(attachment, outgoing, transferring, failed, controller)
        AttachmentKind.AUDIO -> AudioBubble(attachment, outgoing, transferring, failed, percent, speed, controller)
        AttachmentKind.FILE -> FileBubble(attachment, outgoing, transferring, failed, percent, speed, onOpenFile)
    }
}

@Composable
private fun ImageBubble(
    att: MessageAttachment,
    outgoing: Boolean,
    transferring: Boolean,
    failed: Boolean,
    percent: Int,
    onOpen: (String) -> Unit
) {
    val path = att.localPath
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = OinkTheme.colors.surface,
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(OinkTheme.colors.well)
                .clickable(enabled = path != null && !transferring) { path?.let(onOpen) },
            contentAlignment = Alignment.Center
        ) {
            if (path != null) {
                // 按图片原始比例完整显示：用 success 拿到 painter 的 intrinsicSize，
                // 再以 aspectRatio 锁定宽高比，只在单方向上做 max 上限约束。
                // 这样竖图/横图都不会被硬塞进近方形盒子而变成「长长的一条」。
                SubcomposeAsyncImage(
                    model = File(path),
                    contentDescription = att.fileName,
                    modifier = Modifier
                        .widthIn(min = 120.dp, max = 220.dp)
                        .heightIn(max = 280.dp),
                    loading = {
                        Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = LanPrimary)
                        }
                    },
                    error = {
                        Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) { FileFallbackIcon() }
                    },
                    success = { state ->
                        val intrinsic = state.painter.intrinsicSize
                        val ratio = if (intrinsic.width > 0 && intrinsic.height > 0) {
                            intrinsic.width / intrinsic.height
                        } else {
                            1f
                        }
                        Image(
                            painter = state.painter,
                            contentDescription = att.fileName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .widthIn(min = 120.dp, max = 220.dp)
                                .heightIn(max = 280.dp)
                                .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                        )
                    }
                )
            } else {
                // 接收中：固定占位方块 + 进度
                Box(
                    Modifier.size(160.dp).background(OinkTheme.colors.well),
                    contentAlignment = Alignment.Center
                ) {
                    if (transferring) {
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(24.dp))
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = "$percent%",
                                style = OinkTheme.textStyles.caption.copy(color = Color.White)
                            )
                        }
                    } else {
                        FileFallbackIcon()
                    }
                }
            }
            if (path != null && transferring) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "$percent%",
                        style = OinkTheme.textStyles.caption.copy(color = Color.White)
                    )
                }
            }
            if (failed) StatusCorner(failed = true, outgoing = outgoing)
        }
    }
}

@Composable
private fun VoiceBubble(
    att: MessageAttachment,
    outgoing: Boolean,
    transferring: Boolean,
    failed: Boolean,
    controller: ChatMediaController
) {
    val colors = MaterialTheme.colorScheme
    val bg = if (outgoing) LanPrimary else colors.surface
    val fg = if (outgoing) Color.White else colors.onSurface
    val path = att.localPath
    val active = path != null && controller.playingPath == path && controller.isPlaying
    val seconds = (att.durationMs / 1000).coerceAtLeast(1)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        shadowElevation = 1.dp,
        modifier = Modifier
            .widthIn(min = 90.dp, max = 220.dp)
            .clickable(enabled = path != null && !transferring) {
                path?.let { controller.toggle(it, AttachmentKind.VOICE) }
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (transferring) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = fg)
            } else {
                Icon(
                    if (active) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(22.dp)
                )
            }
            BasicText(
                text = if (att.durationMs > 0) "$seconds\"" else "语音",
                style = OinkTheme.textStyles.body.copy(color = fg)
            )
            if (failed) Icon(Icons.Default.Error, null, tint = colors.error, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun AudioBubble(
    att: MessageAttachment,
    outgoing: Boolean,
    transferring: Boolean,
    failed: Boolean,
    percent: Int,
    speed: Long,
    controller: ChatMediaController
) {
    val colors = MaterialTheme.colorScheme
    val bg = if (outgoing) LanPrimary else colors.surface
    val fg = if (outgoing) Color.White else colors.onSurface
    val sub = if (outgoing) Color.White.copy(alpha = 0.85f) else colors.onSurfaceVariant
    val path = att.localPath
    val active = path != null && controller.playingPath == path && controller.isPlaying
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        shadowElevation = 1.dp,
        modifier = Modifier
            .widthIn(max = 260.dp)
            .clickable(enabled = path != null && !transferring) {
                path?.let { controller.toggle(it, AttachmentKind.AUDIO, att.fileName) }
            }
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (outgoing) Color.White.copy(alpha = 0.2f) else LanPrimary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (active) Icons.Default.Pause else Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (outgoing) Color.White else LanPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    BasicText(
                        text = att.fileName,
                        style = OinkTheme.textStyles.body.copy(fontWeight = FontWeight.Medium).copy(color = fg),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        text = att.fileSize.formatFileSize(),
                        style = OinkTheme.textStyles.micro.copy(color = sub)
                    )
                }
            }
            TransferFooter(transferring, failed, percent, speed, outgoing, sub)
        }
    }
}

@Composable
private fun FileBubble(
    att: MessageAttachment,
    outgoing: Boolean,
    transferring: Boolean,
    failed: Boolean,
    percent: Int,
    speed: Long,
    onOpenFile: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val bg = if (outgoing) LanPrimary else colors.surface
    val fg = if (outgoing) Color.White else colors.onSurface
    val sub = if (outgoing) Color.White.copy(alpha = 0.85f) else colors.onSurfaceVariant
    val path = att.localPath
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        shadowElevation = 1.dp,
        modifier = Modifier
            .widthIn(max = 260.dp)
            .clickable(enabled = path != null && !transferring) { path?.let(onOpenFile) }
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (outgoing) Color.White.copy(alpha = 0.2f) else LanPrimary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.InsertDriveFile, null,
                        tint = if (outgoing) Color.White else LanPrimary, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f)) {
                    BasicText(
                        text = att.fileName,
                        style = OinkTheme.textStyles.body.copy(fontWeight = FontWeight.Medium).copy(color = fg),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        text = att.fileSize.formatFileSize(),
                        style = OinkTheme.textStyles.micro.copy(color = sub)
                    )
                }
                if (!transferring && !failed) {
                    Icon(Icons.Default.CheckCircle, null,
                        tint = if (outgoing) Color.White else LanOnline, modifier = Modifier.size(18.dp))
                }
            }
            TransferFooter(transferring, failed, percent, speed, outgoing, sub)
        }
    }
}

@Composable
private fun TransferFooter(
    transferring: Boolean,
    failed: Boolean,
    percent: Int,
    speed: Long,
    outgoing: Boolean,
    sub: Color
) {
    val colors = MaterialTheme.colorScheme
    when {
        transferring -> {
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { percent.coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = if (outgoing) Color.White else LanPrimary,
                trackColor = if (outgoing) Color.White.copy(alpha = 0.25f) else LanPrimary.copy(alpha = 0.2f)
            )
            androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
            BasicText(
                text = "$percent%" + if (speed > 0) "  ·  ${speed.formatSpeed()}" else "",
                style = OinkTheme.textStyles.micro.copy(color = sub)
            )
        }
        failed -> {
            androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
            BasicText(
                text = "发送失败",
                style = OinkTheme.textStyles.micro.copy(color = if (outgoing) Color.White else colors.error)
            )
        }
    }
}

@Composable
private fun FileFallbackIcon() {
    Icon(Icons.Default.InsertDriveFile, null, tint = LanPrimary, modifier = Modifier.size(40.dp))
}

@Composable
private fun StatusCorner(failed: Boolean, outgoing: Boolean) {
    if (failed) {
        Box(Modifier.fillMaxWidth().padding(6.dp), contentAlignment = Alignment.TopEnd) {
            Icon(Icons.Default.Error, null, tint = OinkTheme.colors.danger, modifier = Modifier.size(18.dp))
        }
    }
}
