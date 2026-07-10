package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import zhiqiu.app.fileobservers.core.media.AudioPlayer
import zhiqiu.app.fileobservers.core.media.createAudioPlayer
import zhiqiu.app.fileobservers.domain.model.AttachmentKind

/**
 * 聊天页音频播放控制器：全局单播放器，统一处理「语音」内联播放与「音频文件」迷你播放器。
 * 通过 [rememberChatMediaController] 创建，随页面销毁自动释放。
 */
class ChatMediaController internal constructor(
    private val player: AudioPlayer
) {
    var playingPath by mutableStateOf<String?>(null)
        private set
    var playingKind by mutableStateOf(AttachmentKind.AUDIO)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableIntStateOf(0)
        private set
    var durationMs by mutableIntStateOf(0)
        private set
    var title by mutableStateOf("")
        private set

    /** 点按同一路径：暂停/继续；点按新路径：切换播放。 */
    fun toggle(path: String, kind: AttachmentKind, displayTitle: String = "") {
        if (playingPath == path) {
            if (isPlaying) { player.pause(); isPlaying = false }
            else { player.resume(); isPlaying = true }
            return
        }
        player.stop()
        playingPath = path
        playingKind = kind
        title = displayTitle
        positionMs = 0
        durationMs = 0
        player.setOnPreparedListener { durationMs = player.getDuration() }
        player.setOnCompletionListener { isPlaying = false; positionMs = 0 }
        player.play(path)
        isPlaying = true
    }

    fun seekTo(ms: Int) {
        if (playingPath != null) { player.seekTo(ms); positionMs = ms }
    }

    fun stop() {
        player.stop()
        isPlaying = false
        playingPath = null
        positionMs = 0
        durationMs = 0
    }

    internal fun tick() {
        if (isPlaying) {
            positionMs = player.getPosition()
            if (durationMs == 0) durationMs = player.getDuration()
        }
    }

    internal fun release() = player.release()
}

@Composable
fun rememberChatMediaController(): ChatMediaController {
    val controller = remember { ChatMediaController(createAudioPlayer()) }
    LaunchedEffect(controller.isPlaying, controller.playingPath) {
        while (controller.isPlaying) {
            controller.tick()
            delay(200)
        }
    }
    DisposableEffect(Unit) {
        onDispose { controller.release() }
    }
    return controller
}
