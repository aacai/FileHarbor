package zhiqiu.app.fileobservers.core.media

import android.media.MediaRecorder
import android.os.Build
import zhiqiu.app.fileobservers.getApplicationContext
import java.io.File

class AndroidAudioRecorder : AudioRecorder {
    private var recorder: MediaRecorder? = null
    private var startTime = 0L
    private var outputPath: String? = null

    override val fileExtension: String = "m4a"

    override fun start(outputFilePath: String): Boolean = runCatching {
        stopQuietly()
        val ctx = getApplicationContext()
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ctx != null) {
            MediaRecorder(ctx)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        rec.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64_000)
            setAudioSamplingRate(44_100)
            setOutputFile(outputFilePath)
            prepare()
            start()
        }
        recorder = rec
        outputPath = outputFilePath
        startTime = System.currentTimeMillis()
        true
    }.getOrElse {
        stopQuietly()
        false
    }

    override fun stop(): Long {
        val elapsed = System.currentTimeMillis() - startTime
        runCatching { recorder?.stop() }
        stopQuietly()
        return if (elapsed < 500) 0 else elapsed
    }

    override fun cancel() {
        runCatching { recorder?.stop() }
        stopQuietly()
        outputPath?.let { runCatching { File(it).delete() } }
        outputPath = null
    }

    override fun isRecording(): Boolean = recorder != null

    private fun stopQuietly() {
        runCatching { recorder?.reset() }
        runCatching { recorder?.release() }
        recorder = null
    }
}

actual fun createAudioRecorder(): AudioRecorder = AndroidAudioRecorder()
