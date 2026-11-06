package zhiqiu.app.fileobservers.core.saf

import zhiqiu.app.fileobservers.domain.model.FileInfo

actual fun getPersistedSafTreeUri(): String? = null

actual fun hasSafTreeAccess(): Boolean = false

actual fun scanSafDirectory(path: String): List<FileInfo> = emptyList()

actual fun getSafParentPath(path: String): String? = null

actual fun deleteSafPath(path: String): Boolean = false

actual fun renameSafPath(path: String, newName: String): String? = null
