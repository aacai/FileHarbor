package zhiqiu.app.fileharbor.ohos

import com.tencent.kuikly.core.module.Module
import zhiqiu.app.fileharbor.ohos.archive.ArchiveNativeModule
import zhiqiu.app.fileharbor.ohos.crypto.CryptoNativeModule
import zhiqiu.app.fileharbor.ohos.database.DatabaseNativeModule
import zhiqiu.app.fileharbor.ohos.download.DownloadNativeModule
import zhiqiu.app.fileharbor.ohos.filemanager.FileManagerNativeModule
import zhiqiu.app.fileharbor.ohos.ftpserver.FtpServerNativeModule
import zhiqiu.app.fileharbor.ohos.http.HttpNativeModule
import zhiqiu.app.fileharbor.ohos.httpserver.HttpServerNativeModule
import zhiqiu.app.fileharbor.ohos.signature.SignatureNativeModule
import zhiqiu.app.fileharbor.ohos.ftpclient.FtpClientNativeModule
import zhiqiu.app.fileharbor.ohos.lan.LanDiscoveryNativeModule
import zhiqiu.app.fileharbor.ohos.media.MediaNativeModule
import zhiqiu.app.fileharbor.ohos.scan.ScanNativeModule
import zhiqiu.app.fileharbor.ohos.apkanalyzer.ApkAnalyzerNativeModule
import zhiqiu.app.fileharbor.ohos.webdav.WebDavClientNativeModule

/**
 * 鸿蒙端 NativeModule 统一注入入口。
 * 各 ComposeContainer / Pager 在 willInit() 中调用 [install]，把当前页面的 module() 获取器
 * 暴露给 compat 层（如 java.io.File、java.security.MessageDigest）及业务代码。
 *
 * 注意：必须在 Pager 生命周期启动后调用（willInit 期间模块尚未注册，只保存 provider 闭包）。
 */
object OhosBridge {
    private var provider: ((String) -> Module?)? = null

    fun install(moduleProvider: (String) -> Module?) {
        provider = moduleProvider
    }

    private fun acquire(name: String): Module? = provider?.invoke(name)

    fun fileManager(): FileManagerNativeModule? =
        acquire(FileManagerNativeModule.MODULE_NAME) as? FileManagerNativeModule

    fun download(): DownloadNativeModule? =
        acquire(DownloadNativeModule.MODULE_NAME) as? DownloadNativeModule

    fun signature(): SignatureNativeModule? =
        acquire(SignatureNativeModule.MODULE_NAME) as? SignatureNativeModule

    fun archive(): ArchiveNativeModule? =
        acquire(ArchiveNativeModule.MODULE_NAME) as? ArchiveNativeModule

    fun database(): DatabaseNativeModule? =
        acquire(DatabaseNativeModule.MODULE_NAME) as? DatabaseNativeModule

    fun http(): HttpNativeModule? =
        acquire(HttpNativeModule.MODULE_NAME) as? HttpNativeModule

    fun crypto(): CryptoNativeModule? =
        acquire(CryptoNativeModule.MODULE_NAME) as? CryptoNativeModule

    fun httpServer(): HttpServerNativeModule? =
        acquire(HttpServerNativeModule.MODULE_NAME) as? HttpServerNativeModule

    fun ftpServer(): FtpServerNativeModule? =
        acquire(FtpServerNativeModule.MODULE_NAME) as? FtpServerNativeModule

    fun webDavClient(): WebDavClientNativeModule? =
        acquire(WebDavClientNativeModule.MODULE_NAME) as? WebDavClientNativeModule

    fun ftpClient(): FtpClientNativeModule? =
        acquire(FtpClientNativeModule.MODULE_NAME) as? FtpClientNativeModule

    fun lanDiscovery(): LanDiscoveryNativeModule? =
        acquire(LanDiscoveryNativeModule.MODULE_NAME) as? LanDiscoveryNativeModule

    fun scan(): ScanNativeModule? =
        acquire(ScanNativeModule.MODULE_NAME) as? ScanNativeModule

    fun media(): MediaNativeModule? =
        acquire(MediaNativeModule.MODULE_NAME) as? MediaNativeModule

    fun apkAnalyzer(): ApkAnalyzerNativeModule? =
        acquire(ApkAnalyzerNativeModule.MODULE_NAME) as? ApkAnalyzerNativeModule
}
