package zhiqiu.app.fileobservers.ui.screen.apkextractor

import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * APK 提取页面与文件列表页面之间的跨页面通信通道。
 * - viewApkAsArchive：用户点击"查看"，让文件列表页面以归档预览方式打开 APK
 * - locateFile：用户在提取成功后点击"定位"，让文件列表页面跳转到提取后 APK 所在目录并选中
 */
object ApkExtractorBus {
    val viewApkAsArchive = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val locateFile = MutableSharedFlow<String>(extraBufferCapacity = 1)
}
