package zhiqiu.app.fileobservers.core.media

import javazoom.jl.player.Player
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine

class DesktopAudioPlayer : AudioPlayer {
    private var sourceDataLine: SourceDataLine? = null
    private var playThread: Thread? = null
    private var isPaused = false
    private var isPlayingFlag = false
    private var currentPosition = 0
    private var duration = 0
    private var currentFilePath: String? = null
    private var onCompletionListener: (() -> Unit)? = null
    private var onPreparedListener: (() -> Unit)? = null
    private var mp3Player: Player? = null
    private var mp3Thread: Thread? = null
    private var mp3Paused = false
    private var mp3Position = 0
    private var systemProcess: Process? = null

    override fun play(filePath: String) {
        stop()
        currentFilePath = filePath
        val file = File(filePath)
        if (!file.exists()) return

        val ext = file.extension.lowercase()
        when (ext) {
            "mp3" -> playMp3(filePath)
            "wav" -> playWav(filePath)
            "flac", "ogg", "aac", "m4a", "wma", "opus" -> playViaSystem(filePath)
            else -> playViaSystem(filePath)
        }
    }

    private fun playWav(filePath: String) {
        try {
            val file = File(filePath)
            val audioInputStream = AudioSystem.getAudioInputStream(file)
            val format = audioInputStream.format
            val info = DataLine.Info(SourceDataLine::class.java, format)
            val line = AudioSystem.getLine(info) as SourceDataLine
            sourceDataLine = line

            line.open(format)
            duration = (file.length() * 1000 / format.frameRate / format.frameSize).toInt()
            onPreparedListener?.invoke()

            playThread = Thread {
                try {
                    val bufferSize = 4096
                    val buffer = ByteArray(bufferSize)
                    var bytesRead: Int
                    val startMs = System.currentTimeMillis()

                    line.start()
                    while (audioInputStream.read(buffer).also { bytesRead = it } != -1) {
                        while (isPaused) {
                            Thread.sleep(50)
                        }
                        if (!isPlayingFlag) break
                        line.write(buffer, 0, bytesRead)
                        currentPosition = ((System.currentTimeMillis() - startMs) * (1.0)).toInt().coerceIn(0, duration)
                    }
                    line.drain()
                    line.close()
                    audioInputStream.close()
                    if (isPlayingFlag) {
                        currentPosition = 0
                        isPlayingFlag = false
                        onCompletionListener?.invoke()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }.apply {
                isDaemon = true
                start()
            }
            isPlayingFlag = true
        } catch (e: Exception) {
            e.printStackTrace()
            playViaSystem(filePath)
        }
    }

    private fun playMp3(filePath: String) {
        try {
            val file = File(filePath)
            val bis = BufferedInputStream(FileInputStream(file))
            val player = Player(bis)
            mp3Player = player

            mp3Thread = Thread {
                try {
                    onPreparedListener?.invoke()
                    player.play()
                    if (isPlayingFlag && !mp3Paused) {
                        currentPosition = 0
                        isPlayingFlag = false
                        onCompletionListener?.invoke()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }.apply {
                isDaemon = true
                start()
            }
            isPlayingFlag = true
        } catch (e: Exception) {
            e.printStackTrace()
            playViaSystem(filePath)
        }
    }

    private fun playViaSystem(filePath: String) {
        try {
            val os = System.getProperty("os.name").lowercase()
            val processBuilder = when {
                os.contains("mac") -> ProcessBuilder("afplay", filePath)
                os.contains("linux") -> ProcessBuilder("ffplay", "-nodisp", "-autoexit", filePath)
                os.contains("win") -> ProcessBuilder(
                    "powershell", "-c",
                    "(New-Object Media.SoundPlayer '$filePath').PlaySync()"
                )
                else -> ProcessBuilder("afplay", filePath)
            }
            processBuilder.redirectErrorStream(true)
            val process = processBuilder.start()
            systemProcess = process
            onPreparedListener?.invoke()
            duration = 0
            isPlayingFlag = true

            Thread {
                try {
                    process.waitFor()
                    if (isPlayingFlag) {
                        currentPosition = 0
                        isPlayingFlag = false
                        onCompletionListener?.invoke()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }.apply {
                isDaemon = true
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun pause() {
        isPaused = true
        mp3Paused = true
        try {
            sourceDataLine?.stop()
        } catch (_: Exception) {}
    }

    override fun resume() {
        isPaused = false
        mp3Paused = false
        try {
            sourceDataLine?.start()
        } catch (_: Exception) {}
    }

    override fun stop() {
        isPlayingFlag = false
        isPaused = false
        mp3Paused = false
        currentPosition = 0

        try {
            sourceDataLine?.stop()
            sourceDataLine?.close()
        } catch (_: Exception) {}
        sourceDataLine = null

        try {
            mp3Player?.close()
        } catch (_: Exception) {}
        mp3Player = null

        try {
            systemProcess?.destroyForcibly()
        } catch (_: Exception) {}
        systemProcess = null

        playThread = null
        mp3Thread = null
    }

    override fun isPlaying(): Boolean = isPlayingFlag && !isPaused

    override fun getPosition(): Int = currentPosition

    override fun getDuration(): Int = duration

    override fun seekTo(positionMs: Int) {
        currentPosition = positionMs
    }

    override fun release() {
        stop()
    }

    override fun setOnCompletionListener(listener: () -> Unit) {
        onCompletionListener = listener
    }

    override fun setOnPreparedListener(listener: () -> Unit) {
        onPreparedListener = listener
    }
}

actual fun createAudioPlayer(): AudioPlayer = DesktopAudioPlayer()
