package zhiqiu.app.fileobservers.core.saf

import zhiqiu.app.fileobservers.domain.model.FileInfo

actual fun getPersistedSafTreeUri(): String? = null

actual fun hasSafTreeAccess(): Boolean = false

actual fun scanSafDirectory(path: String): List<FileInfo> = emptyList()

actual fun getSafParentPath(path: String): String? = null

actual fun deleteSafPath(path: String): Boolean = false

actual fun renameSafPath(path: String, newName: String): String? = null

actual fun resolveSafUriForFilePath(filePath: String): String? = null

actual fun buildSafInitialUriForPath(filePath: String): String? = null

actual fun needsSafAuthorization(filePath: String): Boolean = false

actual fun persistSafTreeForFilePath(
    filePath: String,
    treeUri: String,
    asDefaultRoot: Boolean,
): String? = null
