package zhiqiu.app.fileharbor.platform

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

internal enum class WallpaperDesktop {
    MAC, WINDOWS, GNOME, PLASMA, XFCE, CINNAMON, MATE,
}

internal fun wallpaperDesktop(
    os: String = System.getProperty("os.name").orEmpty(),
    desktop: String = System.getenv("XDG_CURRENT_DESKTOP").orEmpty(),
): WallpaperDesktop? {
    val names = desktop.lowercase().split(':')
    return when {
        os.startsWith("Mac", ignoreCase = true) -> WallpaperDesktop.MAC
        os.startsWith("Windows", ignoreCase = true) -> WallpaperDesktop.WINDOWS
        !os.startsWith("Linux", ignoreCase = true) -> null
        "kde" in names || "plasma" in names -> WallpaperDesktop.PLASMA
        "xfce" in names -> WallpaperDesktop.XFCE
        "cinnamon" in names || "x-cinnamon" in names -> WallpaperDesktop.CINNAMON
        "mate" in names -> WallpaperDesktop.MATE
        "gnome" in names || "unity" in names -> WallpaperDesktop.GNOME
        else -> null
    }
}

internal fun applyDesktopWallpaper(source: File, desktop: WallpaperDesktop): Boolean {
    if (!source.isFile) return false
    val image = importWallpaper(source)
    val path = image.absolutePath
    val uri = image.toURI().toASCIIString().replace("'", "%27")
    return when (desktop) {
        WallpaperDesktop.MAC ->
            runWallpaperCommand("/usr/bin/osascript", "-l", "JavaScript", "-e", macWallpaperScript, path) != null
        WallpaperDesktop.WINDOWS ->
            runWallpaperCommand(
                "powershell.exe", "-NoProfile", "-NonInteractive", "-Command", windowsWallpaperScript,
                wallpaperPath = path,
            ) != null
        WallpaperDesktop.PLASMA -> runWallpaperCommand("plasma-apply-wallpaperimage", path) != null
        WallpaperDesktop.GNOME -> {
            val schema = "org.gnome.desktop.background"
            val keys = runWallpaperCommand("gsettings", "list-keys", schema)?.lineSequence()?.toSet().orEmpty()
            setDesktopSetting(schema, "picture-uri", uri) &&
                ("picture-uri-dark" !in keys || setDesktopSetting(schema, "picture-uri-dark", uri))
        }
        WallpaperDesktop.CINNAMON -> setDesktopSetting("org.cinnamon.desktop.background", "picture-uri", uri)
        WallpaperDesktop.MATE -> setDesktopSetting("org.mate.background", "picture-filename", path)
        WallpaperDesktop.XFCE -> {
            val properties = runWallpaperCommand("xfconf-query", "-c", "xfce4-desktop", "-l")
                ?.lineSequence()?.filter { it.startsWith("/backdrop/") && it.endsWith("/last-image") }
                ?.toList().orEmpty()
            properties.isNotEmpty() && properties.map { property ->
                runWallpaperCommand("xfconf-query", "-c", "xfce4-desktop", "-p", property, "-s", path) != null
            }.all { it }
        }
    }
}

private fun importWallpaper(source: File): File {
    val root = File(System.getProperty("user.home"), ".fileharbor/wallpapers")
    Files.createDirectories(root.toPath())
    val bytes = source.readBytes()
    val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }
    val originalExtension = source.extension.lowercase()
    val extension = if (originalExtension in setOf("jpg", "jpeg")) "jpg" else "png"
    val target = File(root, "$hash.$extension")
    if (target.isFile) return target

    val pending = Files.createTempFile(root.toPath(), "wallpaper-", ".tmp")
    try {
        if (originalExtension in setOf("jpg", "jpeg", "png")) {
            Files.write(pending, bytes)
        } else {
            Image.makeFromEncoded(bytes).use { image ->
                checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { encoded ->
                    Files.write(pending, encoded.bytes)
                }
            }
        }
        Files.move(pending, target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        return target
    } finally {
        Files.deleteIfExists(pending)
    }
}

private fun setDesktopSetting(schema: String, key: String, value: String): Boolean =
    runWallpaperCommand("gsettings", "set", schema, key, value) != null

private fun runWallpaperCommand(vararg args: String, wallpaperPath: String? = null): String? {
    val process = ProcessBuilder(*args).apply {
        redirectError(ProcessBuilder.Redirect.DISCARD)
        if (wallpaperPath != null) environment()["FILEHARBOR_WALLPAPER_PATH"] = wallpaperPath
    }.start()
    try {
        if (!process.waitFor(20, TimeUnit.SECONDS) || process.exitValue() != 0) return null
        return process.inputStream.bufferedReader().use { it.readText() }
    } finally {
        if (process.isAlive) process.destroyForcibly()
    }
}

private val macWallpaperScript = """
    ObjC.import('AppKit');
    function run(argv) {
        const workspace = $.NSWorkspace.sharedWorkspace;
        const screens = $.NSScreen.screens;
        const url = $.NSURL.fileURLWithPath(argv[0]);
        if (screens.count === 0) throw Error('No desktop screen');
        for (let i = 0; i < screens.count; i++) {
            const screen = screens.objectAtIndex(i);
            const options = workspace.desktopImageOptionsForScreen(screen);
            if (!workspace.setDesktopImageURLForScreenOptionsError(url, screen, options, null)) {
                throw Error('Unable to set desktop image');
            }
        }
    }
""".trimIndent()

private val windowsWallpaperScript = """
    ${'$'}ErrorActionPreference = 'Stop'
    Add-Type -TypeDefinition @'
    using System.Runtime.InteropServices;
    public static class FileHarborWallpaper {
        [DllImport("user32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
        public static extern bool SystemParametersInfo(uint action, uint parameter, string path, uint flags);
    }
    '@
    if (-not [FileHarborWallpaper]::SystemParametersInfo(20, 0, ${'$'}env:FILEHARBOR_WALLPAPER_PATH, 3)) { exit 1 }
""".trimIndent()
