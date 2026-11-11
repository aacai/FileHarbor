package zhiqiu.app.fileobservers.core.saf

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import zhiqiu.app.fileobservers.domain.model.FileInfo
import zhiqiu.app.fileobservers.getApplicationContext
import java.io.File

private const val PREFS = "saf_storage"
private const val KEY_TREE_URI = "tree_uri"
private const val KEY_EXTRA_TREES = "extra_tree_uris"
private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

private fun prefs(ctx: Context) =
    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

private fun grantFlags(): Int =
    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

fun persistSafTreeUri(context: Context, treeUri: Uri) {
    persistSafTreeForFilePath(
        filePath = "",
        treeUri = treeUri.toString(),
        asDefaultRoot = true,
    )
}

fun clearPersistedSafTreeUri(context: Context) {
    val all = allPersistedTreeUriStrings(context)
    for (raw in all) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(raw),
                grantFlags(),
            )
        }
    }
    prefs(context).edit()
        .remove(KEY_TREE_URI)
        .remove(KEY_EXTRA_TREES)
        .apply()
}

actual fun getPersistedSafTreeUri(): String? {
    val ctx = getApplicationContext() ?: return null
    val raw = prefs(ctx).getString(KEY_TREE_URI, null) ?: return null
    if (!isTreeStillGranted(ctx, raw)) {
        prefs(ctx).edit().remove(KEY_TREE_URI).apply()
        return null
    }
    return raw
}

actual fun hasSafTreeAccess(): Boolean =
    getPersistedSafTreeUri() != null || allExtraTreeUris().isNotEmpty()

private fun isTreeStillGranted(ctx: Context, raw: String): Boolean {
    val uri = Uri.parse(raw)
    return ctx.contentResolver.persistedUriPermissions.any {
        it.uri == uri && it.isReadPermission
    }
}

private fun allExtraTreeUris(): Set<String> {
    val ctx = getApplicationContext() ?: return emptySet()
    val stored = prefs(ctx).getStringSet(KEY_EXTRA_TREES, emptySet()) ?: emptySet()
    val alive = stored.filter { isTreeStillGranted(ctx, it) }.toSet()
    if (alive.size != stored.size) {
        prefs(ctx).edit().putStringSet(KEY_EXTRA_TREES, alive).apply()
    }
    return alive
}

private fun allPersistedTreeUriStrings(ctx: Context): Set<String> {
    val out = linkedSetOf<String>()
    prefs(ctx).getString(KEY_TREE_URI, null)?.let { out += it }
    out += allExtraTreeUris()
    return out.filter { isTreeStillGranted(ctx, it) }.toSet()
}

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
    val treeRoot = findTreeUriCovering(path)
    if (treeRoot != null && path == treeRoot) {
        // 受限树根上一级回到真实 File 父目录（如 …/Android）
        return documentIdToFilePath(
            runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(treeRoot)) }.getOrNull(),
        )?.let { File(it).parent }
    }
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
            ?: documentIdToFilePath(treeDocId)?.let { File(it).parent }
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

actual fun needsSafAuthorization(filePath: String): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
    if (!isRestrictedAndroidStoragePath(filePath)) return false
    return resolveSafUriForFilePath(filePath) == null
}

actual fun buildSafInitialUriForPath(filePath: String): String? {
    val root = restrictedAndroidStorageRoot(filePath)
    val docId = filePathToDocumentId(root) ?: return null
    return DocumentsContract.buildTreeDocumentUri(EXTERNAL_STORAGE_AUTHORITY, docId).toString()
}

actual fun resolveSafUriForFilePath(filePath: String): String? {
    val ctx = getApplicationContext() ?: return null
    val targetId = filePathToDocumentId(filePath) ?: return null
    for (raw in allPersistedTreeUriStrings(ctx)) {
        val treeUri = Uri.parse(raw)
        val treeId =
            runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: continue
        if (targetId == treeId || targetId.startsWith("$treeId/")) {
            return if (targetId == treeId && !raw.contains("/document/")) {
                raw
            } else {
                DocumentsContract.buildDocumentUriUsingTree(treeUri, targetId).toString()
            }
        }
    }
    return null
}

actual fun persistSafTreeForFilePath(
    filePath: String,
    treeUri: String,
    asDefaultRoot: Boolean,
): String? {
    val ctx = getApplicationContext() ?: return null
    val uri = Uri.parse(treeUri)
    return runCatching {
        ctx.contentResolver.takePersistableUriPermission(uri, grantFlags())
        val edit = prefs(ctx).edit()
        if (asDefaultRoot || filePath.isBlank()) {
            edit.putString(KEY_TREE_URI, treeUri)
        }
        val extras = (prefs(ctx).getStringSet(KEY_EXTRA_TREES, emptySet()) ?: emptySet()).toMutableSet()
        extras += treeUri
        edit.putStringSet(KEY_EXTRA_TREES, extras)
        edit.apply()
        if (filePath.isBlank()) {
            treeUri
        } else {
            resolveSafUriForFilePath(filePath)
                ?: run {
                    // 用户选的树可能正好是目标，或选了别的可访问目录：尽量落到树根
                    val treeId = DocumentsContract.getTreeDocumentId(uri)
                    val targetId = filePathToDocumentId(filePath)
                    when {
                        targetId != null && (targetId == treeId || targetId.startsWith("$treeId/")) ->
                            DocumentsContract.buildDocumentUriUsingTree(uri, targetId).toString()
                        else -> treeUri
                    }
                }
        }
    }.getOrNull()
}

private fun findTreeUriCovering(path: String): String? {
    val ctx = getApplicationContext() ?: return null
    if (!isSafPath(path)) return null
    for (raw in allPersistedTreeUriStrings(ctx)) {
        if (path == raw) return raw
        val treeUri = Uri.parse(raw)
        val pathUri = Uri.parse(path)
        val treeId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: continue
        val docId =
            runCatching {
                if (path.contains("/document/")) DocumentsContract.getDocumentId(pathUri)
                else DocumentsContract.getTreeDocumentId(pathUri)
            }.getOrNull() ?: continue
        if (docId == treeId || docId.startsWith("$treeId/")) return raw
    }
    return getPersistedSafTreeUri()
}

/** `/storage/emulated/0/Android/data/x` → `primary:Android/data/x` */
internal fun filePathToDocumentId(path: String): String? {
    val n = path.replace('\\', '/').trimEnd('/')
    val emulated = Regex("^/storage/emulated/0/(.*)$").matchEntire(n)
    if (emulated != null) {
        val rest = emulated.groupValues[1]
        return if (rest.isBlank()) "primary:" else "primary:$rest"
    }
    val sd = Regex("^/storage/([^/]+)/(.*)$").matchEntire(n)
    if (sd != null) {
        val vol = sd.groupValues[1]
        if (vol.equals("emulated", ignoreCase = true)) return null
        val rest = sd.groupValues[2]
        return if (rest.isBlank()) "$vol:" else "$vol:$rest"
    }
    return null
}

internal fun documentIdToFilePath(docId: String?): String? {
    if (docId.isNullOrBlank()) return null
    val colon = docId.indexOf(':')
    if (colon < 0) return null
    val vol = docId.substring(0, colon)
    val rest = docId.substring(colon + 1).trimStart('/')
    return if (vol == "primary") {
        if (rest.isBlank()) "/storage/emulated/0" else "/storage/emulated/0/$rest"
    } else {
        if (rest.isBlank()) "/storage/$vol" else "/storage/$vol/$rest"
    }
}
