package zhiqiu.app.fileharbor.download

/**
 * 纯 KMP 的 m3u8 (HLS) 解析器。
 * 支持 master playlist（多码率变体选择）与 media playlist（分片列表、AES-128 密钥检测）。
 */
object M3u8Parser {

    data class Variant(val bandwidth: Int, val url: String, val resolution: String = "")
    data class Segment(val url: String, val durationSec: Double, val sequence: Int)
    data class MediaInfo(
        val segments: List<Segment>,
        val encrypted: Boolean,
        val totalDurationSec: Double,
        val isLive: Boolean,
    )
    data class Playlist(
        val isMaster: Boolean,
        val variants: List<Variant>,
        val media: MediaInfo?,
    )

    fun isMasterPlaylist(text: String): Boolean =
        text.contains("#EXT-X-STREAM-INF")

    fun parse(text: String, baseUrl: String): Playlist {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.none { it.startsWith("#EXTM3U") }) {
            return Playlist(false, emptyList(), null)
        }
        if (isMasterPlaylist(text)) {
            val variants = mutableListOf<Variant>()
            var pendingBandwidth = -1
            var pendingResolution = ""
            for (line in lines) {
                if (line.startsWith("#EXT-X-STREAM-INF:")) {
                    val attrs = line.substringAfter(":")
                    pendingBandwidth = attrs.substringAfter("BANDWIDTH=", "").substringBefore(',').toIntOrNull() ?: 0
                    pendingResolution = attrs.substringAfter("RESOLUTION=", "").substringBefore(',').trim()
                } else if (!line.startsWith("#") && pendingBandwidth >= 0) {
                    variants.add(Variant(pendingBandwidth, resolve(baseUrl, line), pendingResolution))
                    pendingBandwidth = -1
                }
            }
            return Playlist(true, variants.sortedByDescending { it.bandwidth }, null)
        }
        val segments = mutableListOf<Segment>()
        var duration = 0.0
        var encrypted = false
        for (line in lines) {
            when {
                line.startsWith("#EXTINF:") -> {
                    duration = line.substringAfter(":").substringBefore(',').toDoubleOrNull() ?: 0.0
                }
                line.startsWith("#EXT-X-KEY:") -> {
                    val method = line.substringAfter("METHOD=", "").substringBefore(',').trim()
                    if (method != "NONE") encrypted = true
                }
                !line.startsWith("#") -> {
                    segments.add(Segment(resolve(baseUrl, line), duration, segments.size))
                    duration = 0.0
                }
            }
        }
        val media = MediaInfo(
            segments = segments,
            encrypted = encrypted,
            totalDurationSec = segments.sumOf { it.durationSec },
            isLive = !text.contains("#EXT-X-ENDLIST"),
        )
        return Playlist(false, emptyList(), media)
    }

    /** 将相对 URL 解析为绝对 URL。 */
    fun resolve(baseUrl: String, ref: String): String {
        if (ref.startsWith("http://") || ref.startsWith("https://")) return ref
        val schemeEnd = baseUrl.indexOf("://")
        if (schemeEnd < 0) return ref
        val scheme = baseUrl.substring(0, schemeEnd + 3)
        val rest = baseUrl.substring(schemeEnd + 3)
        val slash = rest.indexOf('/')
        val host = if (slash < 0) rest else rest.substring(0, slash)
        val path = if (slash < 0) "" else rest.substring(slash)
        val combined = if (ref.startsWith("/")) {
            "$scheme$host$ref"
        } else {
            val dir = path.substringBeforeLast('/', "")
            "$scheme$host$dir/$ref"
        }
        return combined.replace("/./", "/")
    }
}
