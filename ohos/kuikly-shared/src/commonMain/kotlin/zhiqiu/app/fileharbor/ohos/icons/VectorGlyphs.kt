package zhiqiu.app.fileharbor.ohos.icons

private fun circle(cx: Float, cy: Float, r: Float): String =
    "M ${cx - r} $cy a $r $r 0 1 0 ${2 * r} 0 a $r $r 0 1 0 ${-2 * r} 0"

private fun roundRect(x: Float, y: Float, w: Float, h: Float, rx: Float): String =
    "M ${x + rx} $y h ${w - 2 * rx} a $rx $rx 0 0 1 $rx $rx v ${h - 2 * rx} " +
        "a $rx $rx 0 0 1 ${-rx} $rx h ${-(w - 2 * rx)} a $rx $rx 0 0 1 ${-rx} ${-rx} " +
        "v ${-(h - 2 * rx)} a $rx $rx 0 0 1 $rx ${-rx} z"

/**
 * 开源矢量图标表，path 数据主应用 okui/oink 的 OinkIcons.kt（20x20 描线，Apache 2.0）
 * 及 Material Icons（24x24 填充，Apache 2.0）。按 FileTypeIcons 的语义命名。
 */
object VectorGlyphs {
    val Folder = VectorGlyph(listOf("M3.5 6A1.5 1.5 0 0 1 5 4.5h3l1.8 2H15A1.5 1.5 0 0 1 16.5 8v6.5A1.5 1.5 0 0 1 15 16H5a1.5 1.5 0 0 1-1.5-1.5V6z"))
    val File = VectorGlyph(listOf(
        "M11.5 3.5h-5A1.5 1.5 0 0 0 5 5v10a1.5 1.5 0 0 0 1.5 1.5h7A1.5 1.5 0 0 0 15 15V7l-3.5-3.5z",
        "M11.5 3.5V7H15",
    ))
    val Archive = VectorGlyph(listOf(
        "M4.5 8v6.5A1.5 1.5 0 0 0 6 16h8a1.5 1.5 0 0 0 1.5-1.5V8M8.3 11.2h3.4",
        roundRect(3f, 4f, 14f, 4f, 1.2f),
    ))
    val Image = VectorGlyph(listOf(
        "M4.2 13.8l3.3-3.3 3 3 2-2 3.3 3.3",
        circle(7.5f, 8f, 1.3f),
        roundRect(3.5f, 4f, 13f, 12f, 2.5f),
    ))
    val Play = VectorGlyph(listOf("M7 4.6v10.8a.7.7 0 0 0 1.1.6l8-5.4a.7.7 0 0 0 0-1.2l-8-5.4A.7.7 0 0 0 7 4.6z"), fill = true)
    val MusicNote = VectorGlyph(listOf(
        "M8 15.5V5.5l8-1.5v10",
        circle(6f, 15.5f, 2f),
        circle(14f, 14f, 2f),
    ))
    val Android = VectorGlyph(listOf(
        "M5 10h10M5 10a5 5 0 0 1 10 0M7 6l-1-1.5M13 6l1-1.5",
        roundRect(5f, 10f, 10f, 5f, 1.5f),
        circle(8f, 12f, 0.5f),
        circle(12f, 12f, 0.5f),
    ))
    val Apps = VectorGlyph(listOf(
        roundRect(3.5f, 3.5f, 5.5f, 5.5f, 1.5f),
        roundRect(11f, 3.5f, 5.5f, 5.5f, 1.5f),
        roundRect(3.5f, 11f, 5.5f, 5.5f, 1.5f),
        roundRect(11f, 11f, 5.5f, 5.5f, 1.5f),
    ))
    val Search = VectorGlyph(listOf("M13.2 13.2L17 17", circle(9f, 9f, 5.5f)))
    val Settings = VectorGlyph(listOf(
        "M8.6 3h2.8l.5 2 1.8 1 2-.6 1.4 2.4-1.5 1.5v1.4l1.5 1.5-1.4 2.4-2-.6-1.8 1-.5 2H8.6l-.5-2-1.8-1-2 .6-1.4-2.4 1.5-1.5V9.3L2.9 7.8l1.4-2.4 2 .6 1.8-1z",
        circle(10f, 10f, 2.5f),
    ))
    val Download = VectorGlyph(listOf("M10 3.5v9M6.5 9.5L10 13l3.5-3.5M4.5 16.5h11"))
    val Bookmark = VectorGlyph(listOf("M5.5 4.5A1.5 1.5 0 0 1 7 3h6a1.5 1.5 0 0 1 1.5 1.5v12L10 13.5l-4.5 3v-12z"))
    val Trash = VectorGlyph(listOf("M4.5 6h11M8 6V4.5h4V6M6 6l.7 8.8a1.6 1.6 0 0 0 1.6 1.5h3.4a1.6 1.6 0 0 0 1.6-1.5L14 6"))
    val Edit = VectorGlyph(listOf("M4 16l.8-3.3L13.4 4a1.7 1.7 0 0 1 2.4 0l.2.2a1.7 1.7 0 0 1 0 2.4L7.3 15.2 4 16z"))
    val Plus = VectorGlyph(listOf("M10 4.5v11M4.5 10h11"))
    val Check = VectorGlyph(listOf("M4.5 10.5l3.5 3.5 7.5-8"))
    val Close = VectorGlyph(listOf("M5.5 5.5l9 9M14.5 5.5l-9 9"))
    val ChevronRight = VectorGlyph(listOf("M7.5 4.5L13 10l-5.5 5.5"))
    val ChevronLeft = VectorGlyph(listOf("M12.5 4.5L7 10l5.5 5.5"))
    val Lock = VectorGlyph(listOf("M7 9V6.5a3 3 0 0 1 6 0V9", roundRect(4.5f, 9f, 11f, 7.5f, 2f)))
    val Menu = VectorGlyph(listOf("M3.5 6h13M3.5 10h13M3.5 14h13"))
    val More = VectorGlyph(listOf("M5 10v.1M10 10v.1M15 10v.1"), strokeWidth = 2.6f)
    val Share = VectorGlyph(listOf("M10 12.5V3.5M6.8 6.5L10 3.5l3.2 3M5 10v5a1.5 1.5 0 0 0 1.5 1.5h7A1.5 1.5 0 0 0 15 15v-5"))

    /** 按文件类型映射，与 FileTypeIcons 的规则顺序一致。 */
    fun forFile(name: String, isDir: Boolean): VectorGlyph = when {
        isDir -> Folder
        name.endsWith(".apk", true) || name.endsWith(".hap", true) -> Android
        name.endsWith(".zip", true) || name.endsWith(".rar", true) || name.endsWith(".7z", true) ||
            name.endsWith(".tar", true) || name.endsWith(".gz", true) -> Archive
        name.endsWith(".png", true) || name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) ||
            name.endsWith(".webp", true) || name.endsWith(".gif", true) || name.endsWith(".bmp", true) -> Image
        name.endsWith(".mp4", true) || name.endsWith(".mkv", true) || name.endsWith(".avi", true) ||
            name.endsWith(".mov", true) -> Play
        name.endsWith(".mp3", true) || name.endsWith(".wav", true) || name.endsWith(".flac", true) ||
            name.endsWith(".m4a", true) -> MusicNote
        else -> File
    }
}
