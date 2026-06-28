package zhiqiu.app.fileobservers.core.media

interface AudioPlayer {
    fun play(filePath: String)
    fun pause()
    fun resume()
    fun stop()
    fun isPlaying(): Boolean
    fun getPosition(): Int
    fun getDuration(): Int
    fun seekTo(positionMs: Int)
    fun release()
    fun setOnCompletionListener(listener: () -> Unit)
    fun setOnPreparedListener(listener: () -> Unit)
}

expect fun createAudioPlayer(): AudioPlayer
