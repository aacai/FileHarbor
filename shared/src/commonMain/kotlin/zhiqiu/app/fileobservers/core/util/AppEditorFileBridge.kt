package zhiqiu.app.fileobservers.core.util

import zhiqiu.app.fileobservers.core.ftp.FtpFileResolver
import zhiqiu.codeeditor.EditorFileBridge

/** 编辑器宿主桥接：本地保存后回传 FTP/SFTP，APK 内二进制 XML 回编译并用 testkey 重签名。 */
object AppEditorFileBridge : EditorFileBridge {
    override suspend fun onLocalSaved(path: String) {
        FtpFileResolver.uploadBack(path)
    }

    override fun prepareForRecompile(content: String): String =
        XmlResourceAnnotator.stripAnnotations(content)

    override fun recompile(
        apkPath: String,
        entryName: String,
        content: String,
    ): Result<Unit> = ApkXmlRecompiler.recompile(apkPath, entryName, content)

    override val recompileSuccessMessage: String
        get() = "回编译成功，已用 testkey 重新签名"
}
