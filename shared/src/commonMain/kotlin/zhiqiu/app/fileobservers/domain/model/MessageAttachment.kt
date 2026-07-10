package zhiqiu.app.fileobservers.domain.model

import kotlinx.serialization.Serializable

/**
 * 聊天附件类型。由文件名/MIME 推导，用于决定气泡样式与打开方式。
 */
enum class AttachmentKind {
    IMAGE,   // 图片：点击进入 ImagePreviewScreen
    VOICE,   // 语音：气泡内点按播放（文件名以 voice_ 前缀标记）
    AUDIO,   // 音频文件：顶栏下方迷你播放器
    FILE;    // 其它文件

    companion object {
        private val IMAGE_EXT = setOf("jpg", "jpeg", "png", "gif", "bmp", "webp", "heic", "heif", "avif")
        private val AUDIO_EXT = setOf("mp3", "wav", "flac", "m4a", "aac", "ogg", "opus", "wma")

        /** 语音消息统一使用该文件名前缀，便于对端区分「语音」与「音频文件」。 */
        const val VOICE_PREFIX = "voice_"

        fun of(fileName: String, mimeType: String = ""): AttachmentKind {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val isAudio = ext in AUDIO_EXT || mimeType.startsWith("audio/")
            return when {
                fileName.startsWith(VOICE_PREFIX) && isAudio -> VOICE
                ext in IMAGE_EXT || mimeType.startsWith("image/") -> IMAGE
                isAudio -> AUDIO
                else -> FILE
            }
        }

        /** 从语音文件名 voice_<时间戳>_<时长ms>.<ext> 解析时长；无法解析返回 0。 */
        fun voiceDurationOf(fileName: String): Long =
            fileName.substringBeforeLast('.').substringAfterLast('_').toLongOrNull() ?: 0L
    }
}

/**
 * 聊天消息附件（图片/语音/音频/文件）。
 * 依附于 [TextMessage]，从而复用现有的持久化、去重、按对端分桶与双向可见能力。
 *
 * @property sessionId 关联的实时传输会话（用于叠加进度）
 * @property localPath 本机可读路径（发送方=源文件；接收方=落盘文件），传输完成前接收方可能为空
 * @property durationMs 语音/音频时长（未知为 0，播放后回填）
 */
@Serializable
data class MessageAttachment(
    val sessionId: String,
    val fileName: String,
    val fileSize: Long,
    val mimeType: String = "",
    val kind: AttachmentKind = AttachmentKind.FILE,
    val localPath: String? = null,
    val durationMs: Long = 0
)
