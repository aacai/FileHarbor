package zhiqiu.app.fileobservers.core.media

import android.media.MediaPlayer
import java.io.File

class AndroidAudioPlayer : AudioPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var onCompletionListener: (() -> Unit)? = null
    private var onPreparedListener: (() -> Unit)? = null

    override fun play(filePath: String) {
        stop()
        val file = File(filePath)
        if (!file.exists()) return

        mediaPlayer = MediaPlayer().apply {
            setDataSource(filePath)
            setOnPreparedListener {
                onPreparedListener?.invoke()
                start()
            }
            setOnCompletionListener {
                onCompletionListener?.invoke()
            }
            setOnErrorListener { _, _, _ ->
                release()
                true
            }
            prepareAsync()
        }
    }

    override fun pause() {
        mediaPlayer?.let {
            if (it.isPlaying) it.pause()
        }
    }

    override fun resume() {
        mediaPlayer?.start()
    }

    override fun stop() {
        mediaPlayer?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    override fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true

    override fun getPosition(): Int = mediaPlayer?.currentPosition ?: 0

    override fun getDuration(): Int = mediaPlayer?.duration ?: 0

    override fun seekTo(positionMs: Int) {
        mediaPlayer?.seekTo(positionMs)
    }

    override fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
    }

    override fun setOnCompletionListener(listener: () -> Unit) {
        onCompletionListener = listener
    }

    override fun setOnPreparedListener(listener: () -> Unit) {
        onPreparedListener = listener
    }
}

actual fun createAudioPlayer(): AudioPlayer = AndroidAudioPlayer()
