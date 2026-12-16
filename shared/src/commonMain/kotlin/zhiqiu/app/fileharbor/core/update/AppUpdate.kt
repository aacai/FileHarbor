package zhiqiu.app.fileharbor.core.update

import kotlinx.serialization.Serializable

@Serializable
data class ReleaseAsset(
    val name: String,
    val browser_download_url: String,
    val size: Long = 0,
    val digest: String? = null,
)

@Serializable
data class AppRelease(
    val tag_name: String,
    val name: String? = null,
    val body: String? = null,
    val html_url: String,
    val assets: List<ReleaseAsset> = emptyList(),
)

sealed interface UpdateCheck {
    data object NoRelease : UpdateCheck
    data object Current : UpdateCheck
    data class Available(val release: AppRelease, val assets: List<ReleaseAsset>) : UpdateCheck
}

expect suspend fun checkAppUpdate(): UpdateCheck
expect suspend fun downloadAppUpdate(
    asset: ReleaseAsset,
    onProgress: (Long, Long) -> Unit,
): String

/** Compare release tags with the same version format used by the app. */
fun compareReleaseVersions(left: String, right: String): Int? {
    fun parse(value: String): Pair<List<Long>, String?>? {
        val match = Regex("""^[vV]?(\d+(?:\.\d+)*)(?:-([0-9A-Za-z.-]+))?(?:\+[0-9A-Za-z.-]+)?$""")
            .matchEntire(value.trim()) ?: return null
        val numbers = match.groupValues[1].split('.').map { it.toLongOrNull() ?: return null }
        return numbers to match.groupValues[2].ifEmpty { null }
    }
    val (a, ap) = parse(left) ?: return null
    val (b, bp) = parse(right) ?: return null
    for (i in 0 until maxOf(a.size, b.size)) {
        val cmp = (a.getOrNull(i) ?: 0).compareTo(b.getOrNull(i) ?: 0)
        if (cmp != 0) return cmp
    }
    if (ap == bp) return 0
    if (ap == null) return 1
    if (bp == null) return -1
    val aa = ap.split('.')
    val bb = bp.split('.')
    for (i in 0 until minOf(aa.size, bb.size)) {
        val x = aa[i].toLongOrNull()
        val y = bb[i].toLongOrNull()
        val cmp = when {
            x != null && y != null -> x.compareTo(y)
            x != null -> -1
            y != null -> 1
            else -> aa[i].compareTo(bb[i])
        }
        if (cmp != 0) return cmp
    }
    return aa.size.compareTo(bb.size)
}

internal expect fun updatePackageKind(): String
internal expect fun updateDirectory(): String
