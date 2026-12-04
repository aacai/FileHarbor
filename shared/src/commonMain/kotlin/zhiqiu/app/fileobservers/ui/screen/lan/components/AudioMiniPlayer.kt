package zhiqiu.app.fileobservers.ui.screen.lan.components
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.LinearProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.domain.model.AttachmentKind

/**
 * 顶栏下方的音频迷你播放器：进度条 + 标题 + 播放/暂停 + 关闭。仅在播放「音频文件」时显示。
 */
@Composable
fun AudioMiniPlayer(
    controller: ChatMediaController,
    modifier: Modifier = Modifier
) {
    val visible = controller.playingPath != null && controller.playingKind == AttachmentKind.AUDIO
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        val colors = MaterialTheme.colorScheme
        val progress = if (controller.durationMs > 0) {
            (controller.positionMs.toFloat() / controller.durationMs).coerceIn(0f, 1f)
        } else 0f
        Surface(color = colors.surface, tonalElevation = 2.dp, modifier = modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.MusicNote, null, tint = LanPrimary, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = controller.title.ifBlank { "音频" },
                            style = OinkTheme.textStyles.body.copy(color = colors.onSurface),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            text = "${formatMs(controller.positionMs)} / ${formatMs(controller.durationMs)}",
                            style = OinkTheme.textStyles.micro.copy(color = colors.onSurfaceVariant)
                        )
                    }
                    IconButton(onClick = {
                        controller.toggle(controller.playingPath!!, AttachmentKind.AUDIO, controller.title)
                    }) {
                        Icon(
                            if (controller.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = LanPrimary
                        )
                    }
                    IconButton(onClick = { controller.stop() }) {
                        Icon(Icons.Default.Close, null, tint = colors.onSurfaceVariant)
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = LanPrimary,
                    trackColor = LanPrimary.copy(alpha = 0.15f)
                )
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    if (ms <= 0) return "00:00"
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return (if (m < 10) "0$m" else "$m") + ":" + (if (s < 10) "0$s" else "$s")
}
