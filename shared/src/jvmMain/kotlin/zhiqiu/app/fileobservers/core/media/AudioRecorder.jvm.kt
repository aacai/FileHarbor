package zhiqiu.app.fileobservers.core.media

import java.io.File
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.TargetDataLine
import kotlin.concurrent.thread

class DesktopAudioRecorder : AudioRecorder {
    private var line: TargetDataLine? = null
    private var writer: Thread? = null
    private var startTime = 0L
    private var outputPath: String? = null
    @Volatile private var recording = false

    override val fileExtension: String = "wav"

    private val format = AudioFormat(44_100f, 16, 1, true, false)

    override fun start(outputFilePath: String): Boolean = runCatching {
        cancel()
        val info = DataLine.Info(TargetDataLine::class.java, format)
        if (!AudioSystem.isLineSupported(info)) return false
        val dataLine = AudioSystem.getLine(info) as TargetDataLine
        dataLine.open(format)
        dataLine.start()
        line = dataLine
        outputPath = outputFilePath
        recording = true
        startTime = System.currentTimeMillis()
        writer = thread(start = true) {
            runCatching {
                val stream = javax.sound.sampled.AudioInputStream(dataLine)
                AudioSystem.write(stream, AudioFileFormat.Type.WAVE, File(outputFilePath))
            }
        }
        true
    }.getOrElse {
        cancel()
        false
    }

    override fun stop(): Long {
        val elapsed = System.currentTimeMillis() - startTime
        recording = false
        runCatching { line?.stop() }
        runCatching { line?.close() }
        runCatching { writer?.join(1000) }
        line = null
        writer = null
        return if (elapsed < 500) 0 else elapsed
    }

    override fun cancel() {
        recording = false
        runCatching { line?.stop() }
        runCatching { line?.close() }
        line = null
        writer = null
        outputPath?.let { runCatching { File(it).delete() } }
        outputPath = null
    }

    override fun isRecording(): Boolean = recording

}

actual fun createAudioRecorder(): AudioRecorder = DesktopAudioRecorder()
