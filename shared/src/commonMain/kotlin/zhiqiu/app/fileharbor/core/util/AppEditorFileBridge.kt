package zhiqiu.app.fileharbor.core.util

import zhiqiu.app.fileharbor.core.ftp.FtpFileResolver
import zhiqiu.app.fileharbor.ui.screen.filelist.ArchiveInPlaceDirtyBridge
import zhiqiu.codeeditor.EditorFileBridge

/** 编辑器宿主桥接：本地保存后回传 FTP/SFTP；APK 内二进制 XML 回编译，签名推迟到退出 ZIP 视图。 */
object AppEditorFileBridge : EditorFileBridge {
    override suspend fun onLocalSaved(path: String) {
        FtpFileResolver.uploadBack(path)
    }

    override fun prepareForRecompile(content: String): String =
        XmlResourceAnnotator.stripAnnotations(content)

    override fun validateRecompile(apkPath: String, entryName: String, content: String): Result<Unit> =
        ApkXmlRecompiler.validate(apkPath, entryName, content)

    override fun recompile(
        apkPath: String,
        entryName: String,
        content: String,
    ): Result<Unit> =
        ApkXmlRecompiler.recompile(apkPath, entryName, content, resign = false).onSuccess {
            ArchiveInPlaceDirtyBridge.mark(apkPath, entryName)
        }

    override val recompileSuccessMessage: String
        get() = "回编译成功，退出 APK 预览时再签名"
}
