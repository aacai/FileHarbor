package zhiqiu.app.fileharbor.ui.screen.filelist

internal const val DefaultRenameTemplate = "{S}_{Index}.{P}"

/** Expand against the original list order, even when earlier operations are skipped. */
internal fun batchFileName(name: String, index: Int, template: String): String {
    val dot = name.lastIndexOf('.')
    val stem = if (dot > 0) name.take(dot) else name
    val extension = if (dot > 0) name.substring(dot + 1) else ""
    val pattern = if (extension.isEmpty()) template.replace(".{P}", "") else template
    return pattern.replace("{S}", stem)
        .replace("{Index}", (index + 1).toString())
        .replace("{P}", extension)
}

internal fun isChildName(name: String) =
    name.isNotBlank() && name != "." && name != ".." && '/' !in name && '\u0000' !in name

internal fun numberedSibling(name: String, directory: Boolean, number: Int): String {
    val dot = name.lastIndexOf('.')
    val split = if (directory || dot <= 0) name.length else dot
    return name.take(split) + " ($number)" + name.drop(split)
}

internal fun isSameOrDescendant(path: String, root: String): Boolean =
    path == root || path.startsWith(root.trimEnd('/') + "/")
