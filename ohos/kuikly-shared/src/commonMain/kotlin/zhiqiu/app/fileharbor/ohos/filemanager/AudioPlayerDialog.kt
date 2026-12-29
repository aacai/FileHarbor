package zhiqiu.app.fileharbor.ohos.filemanager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.gestures.detectTapGestures
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.foundation.shape.CircleShape
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.foundation.text.BasicText
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.input.pointer.pointerInput
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyph
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon
import zhiqiu.app.fileharbor.ohos.media.MediaNativeModule

private val pauseGlyph = VectorGlyph(listOf("M7 4.5v11M13 4.5v11"), strokeWidth = 2.6f)
private val rewindGlyph = VectorGlyph(listOf("M11.5 5.5L7 10l4.5 4.5M7 10h6.5a3 3 0 1 1 0 6H11"), strokeWidth = 1.8f)
private val forwardGlyph = VectorGlyph(listOf("M8.5 5.5L13 10l-4.5 4.5M13 10H6.5a3 3 0 1 0 0 6H9"), strokeWidth = 1.8f)

private fun formatDuration(ms: Int): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

/** 音频播放弹窗，对齐主工程 AudioPlayerDialog。 */
@Composable
internal fun AudioPlayerDialog(
    file: FileEntry,
    media: MediaNativeModule,
    onClose: () -> Unit,
) {
    val labels = Res.string
    val corner = RoundedCornerShape(8.dp)
    var position by remember(file.path) { mutableStateOf(0) }
    var duration by remember(file.path) { mutableStateOf(0) }
    var playing by remember(file.path) { mutableStateOf(false) }
    var ready by remember(file.path) { mutableStateOf(false) }
    DisposableEffect(file.path) {
        ready = false
        media.audioPlay(file.path) { raw ->
            if (raw?.optBoolean("ok") == true) {
                duration = raw.optInt("duration")
                position = 0
                playing = true
                ready = true
            }
        }
        onDispose { media.audioStop {} }
    }
    LaunchedEffect(ready, playing) {
        while (playing) {
            delay(250)
            media.audioStatus { raw ->
                if (raw?.optBoolean("ok") == true) {
                    position = raw.optInt("position", position)
                    val d = raw.optInt("duration", duration)
                    if (d > 0) duration = d
                }
            }
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(filePalette.scrim).clickable(onClick = onClose))
        Column(
            Modifier.padding(gutter).widthIn(max = 400.dp).fillMaxWidth()
                .background(filePalette.card, corner).padding(gutter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(file.name, modifier = Modifier.fillMaxWidth(), style = heading,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(24.dp))
            Box(Modifier.size(120.dp).background(filePalette.accentSoft, CircleShape),
                contentAlignment = Alignment.Center) {
                VectorIcon(VectorGlyphs.MusicNote, filePalette.accentText, Modifier.size(56.dp))
            }
            Spacer(Modifier.height(24.dp))
            if (!ready) {
                Box(Modifier.fillMaxWidth().height(4.dp).background(filePalette.line, RoundedCornerShape(2.dp)))
                Spacer(Modifier.height(8.dp))
                BasicText(stringResource(labels.loading), style = muted)
            } else {
                Column(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.fillMaxWidth().height(20.dp)
                            .pointerInput(duration) {
                                val width = size.width.toFloat()
                                detectTapGestures { offset ->
                                    if (duration > 0 && width > 0f) {
                                        val next = (offset.x / width * duration).toInt().coerceIn(0, duration)
                                        media.audioSeek(next) { position = next }
                                    }
                                }
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(Modifier.fillMaxWidth().height(4.dp).background(filePalette.line, RoundedCornerShape(2.dp)))
                        val ratio = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                        Box(Modifier.fillMaxWidth(ratio).height(4.dp).background(filePalette.accent, RoundedCornerShape(2.dp)))
                        Box(Modifier.offset(x = (20.dp * ratio) - 8.dp).size(12.dp)
                            .background(filePalette.accent, CircleShape))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BasicText(formatDuration(position), style = muted)
                        BasicText(formatDuration(duration), style = muted)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clickable {
                        val next = (position - 10_000).coerceAtLeast(0)
                        media.audioSeek(next) { position = next }
                    }, contentAlignment = Alignment.Center) {
                        VectorIcon(rewindGlyph, filePalette.text, Modifier.size(28.dp))
                    }
                    Box(Modifier.size(64.dp).background(filePalette.accent, CircleShape)
                        .clickable {
                            if (playing) media.audioPause { playing = false }
                            else media.audioPlay(file.path) { raw ->
                                if (raw?.optBoolean("ok") == true) {
                                    duration = raw.optInt("duration", duration)
                                    playing = true
                                }
                            }
                        }, contentAlignment = Alignment.Center) {
                        VectorIcon(if (playing) pauseGlyph else VectorGlyphs.Play,
                            filePalette.onAccent, Modifier.size(36.dp))
                    }
                    Box(Modifier.size(48.dp).clickable {
                        val next = (position + 10_000).coerceAtMost(duration)
                        media.audioSeek(next) { position = next }
                    }, contentAlignment = Alignment.Center) {
                        VectorIcon(forwardGlyph, filePalette.text, Modifier.size(28.dp))
                    }
                }
            }
            Spacer(Modifier.height(inset))
            OptionRow(MenuOption(stringResource(labels.close), VectorGlyphs.Close) {},
                Modifier.fillMaxWidth(), onClose, centered = true)
        }
    }
}
