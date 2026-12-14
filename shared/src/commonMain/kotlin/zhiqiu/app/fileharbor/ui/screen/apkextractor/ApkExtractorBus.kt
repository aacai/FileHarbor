package zhiqiu.app.fileharbor.ui.screen.apkextractor

import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * APK 提取页面与文件列表页面之间的跨页面通信通道。
 * - viewInstallDir：用户点击"查看"，让文件列表页面跳转到 APK 所在安装目录
 *   （含 data、lib、base.apk），并选中 base.apk；后续点击文件走文件列表原有逻辑。
 * - locateFile：用户在提取成功后点击"定位"，让文件列表页面跳转到提取后 APK 所在目录并选中。
 */
object ApkExtractorBus {
    val viewInstallDir = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val locateFile = MutableSharedFlow<String>(extraBufferCapacity = 1)
}
