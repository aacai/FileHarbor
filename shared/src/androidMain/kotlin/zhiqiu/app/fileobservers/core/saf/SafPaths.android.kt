package zhiqiu.app.fileobservers.core.saf

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.getApplicationContext

private const val PREFS = "saf_storage"
private const val KEY_TREE_URI = "tree_uri"

private fun prefs(ctx: Context) =
    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

fun persistSafTreeUri(context: Context, treeUri: Uri) {
    val flags =
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    context.contentResolver.takePersistableUriPermission(treeUri, flags)
    prefs(context).edit().putString(KEY_TREE_URI, treeUri.toString()).apply()
}

fun clearPersistedSafTreeUri(context: Context) {
    val raw = prefs(context).getString(KEY_TREE_URI, null) ?: return
    runCatching {
        val uri = Uri.parse(raw)
        context.contentResolver.releasePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
    }
    prefs(context).edit().remove(KEY_TREE_URI).apply()
}

actual fun getPersistedSafTreeUri(): String? {
    val ctx = getApplicationContext() ?: return null
    val raw = prefs(ctx).getString(KEY_TREE_URI, null) ?: return null
    val uri = Uri.parse(raw)
    val stillGranted =
        ctx.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isReadPermission
        }
    if (!stillGranted) {
        prefs(ctx).edit().remove(KEY_TREE_URI).apply()
        return null
    }
    return raw
}

actual fun hasSafTreeAccess(): Boolean = getPersistedSafTreeUri() != null

/**
 * tree 根 URI 不含 `/document/`；子项为 tree 下的 document URI。
 */
private fun resolveDocument(path: String): DocumentFile? {
    val ctx = getApplicationContext() ?: return null
    val uri = Uri.parse(path)
    return if (path.contains("/document/")) {
        DocumentFile.fromSingleUri(ctx, uri)
    } else {
        DocumentFile.fromTreeUri(ctx, uri)
    }
}

actual fun scanSafDirectory(path: String): List<FileInfo> {
    val dir = resolveDocument(path) ?: return emptyList()
    if (!dir.isDirectory) return emptyList()
    return dir.listFiles().mapNotNull { child ->
        val childUri = child.uri?.toString() ?: return@mapNotNull null
        val name = child.name ?: return@mapNotNull null
        FileInfo(
            name = name,
            path = childUri,
            size = if (child.isDirectory) 0L else child.length(),
            lastModified = child.lastModified(),
            isDirectory = child.isDirectory,
            mimeType = if (child.isDirectory) {
                "inode/directory"
            } else {
                child.type ?: "application/octet-stream"
            },
        )
    }
}

actual fun getSafParentPath(path: String): String? {
    val ctx = getApplicationContext() ?: return null
    val treeRoot = getPersistedSafTreeUri()
    if (treeRoot != null && path == treeRoot) return null
    if (!path.contains("/document/")) return null

    val uri = Uri.parse(path)
    val docId =
        runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
            ?: return treeRoot
    val treeDocId =
        runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            ?: return treeRoot
    val slash = docId.lastIndexOf('/')
    if (slash <= 0 || docId == treeDocId) {
        return treeRoot
    }
    val parentId = docId.substring(0, slash)
    val parentUri = DocumentsContract.buildDocumentUriUsingTree(uri, parentId)
    return parentUri.toString()
}

actual fun deleteSafPath(path: String): Boolean {
    val doc = resolveDocument(path) ?: return false
    return deleteRecursive(doc)
}

private fun deleteRecursive(doc: DocumentFile): Boolean {
    if (doc.isDirectory) {
        doc.listFiles().forEach { child ->
            if (!deleteRecursive(child)) return false
        }
    }
    return doc.delete()
}

actual fun renameSafPath(path: String, newName: String): String? {
    val doc = resolveDocument(path) ?: return null
    if (!doc.renameTo(newName)) return null
    return doc.uri?.toString()
}
