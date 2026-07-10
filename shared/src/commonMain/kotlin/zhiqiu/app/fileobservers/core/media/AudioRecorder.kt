package zhiqiu.app.fileobservers.core.media

/**
 * 录音器抽象（语音消息）。平台实现：Android=MediaRecorder(m4a/AAC)，Desktop=WAV。
 */
interface AudioRecorder {
    /** 开始录音写入 [outputFilePath]；返回是否成功启动。 */
    fun start(outputFilePath: String): Boolean

    /** 停止并返回录音时长（毫秒）；失败或过短返回 0。 */
    fun stop(): Long

    /** 取消录音并删除临时文件。 */
    fun cancel()

    fun isRecording(): Boolean

    /** 平台推荐的录音文件扩展名（不含点）。 */
    val fileExtension: String
}

expect fun createAudioRecorder(): AudioRecorder
