package zhiqiu.app.fileharbor.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.PointerType
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.awt.Component
import java.awt.Window
import javax.swing.RootPaneContainer

/** macOS 标题栏高度（pt/dp），与系统原生标题栏基本一致。 */
private const val MAC_TITLE_BAR_HEIGHT = 28f

// Windows DWM 属性：标题栏深浅色、背景色、文字色
private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
private const val DWMWA_CAPTION_COLOR = 35
private const val DWMWA_TEXT_COLOR = 36

// COLORREF 为 0x00BBGGRR，取自 OinkColors.bg：浅 #F9F9FB / 深 #1B1A18
private const val CAPTION_LIGHT = 0x00FBF9F9
private const val CAPTION_DARK = 0x00181A1B
private const val TEXT_LIGHT = 0x00000000
private const val TEXT_DARK = 0x00FFFFFF

/**
 * 成功启用「内容延伸进标题栏」后，Compose 内容需要预留的顶部内边距。
 * 用 mutableState 承载，安装成功后触发重组，让内容向下偏移避开红绿灯。
 */
private var titleBarInset by mutableStateOf(0.dp)

/** Windows 主窗口引用与当前主题深浅，主题切换时由 ApplySystemBarStyle 更新并重新着色。 */
private var windowsWindow: Window? = null
private var windowsDark = false

@Composable
actual fun ApplySystemBarStyle(isDark: Boolean, followSystem: Boolean) {
    when {
        isMacOs() -> {
            // 系统属性影响之后新创建的窗口（如各类 Dialog）。
            // followSystem 时为 "system"，由 macOS 实时驱动外观；否则强制匹配应用内选择的深浅色。
            System.setProperty(
                "apple.awt.application.appearance",
                if (followSystem) "system" else if (isDark) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua"
            )

            // 立即应用到已存在的窗口（主窗口与所有已打开的 Dialog）。
            // 这会影响原生红绿灯按钮/窗口阴影等系统元素的深浅，使其与主题一致。
            val appearance = if (followSystem) null else if (isDark) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua"
            applyAppearanceToExistingWindows(appearance)
        }

        isWindows() -> {
            windowsDark = isDark
            applyWindowsTitleBar()
        }
    }
}

@Composable
actual fun rememberTitleBarContentInset(): Dp = titleBarInset

/**
 * 在 macOS 上让窗口内容延伸进标题栏，并让标题栏背景透明。
 *
 * 原理（OpenJDK 原生 client property，不依赖 JBR）：
 * - `apple.awt.fullWindowContent`：客户区延伸到标题栏区域
 * - `apple.awt.transparentTitleBar`：标题栏不再绘制系统材质，透出下方 Compose 背景
 * - `apple.awt.windowTitleVisible`：隐藏系统标题文字，避免叠在内容上
 *
 * 于是标题栏颜色 = App 背景色（深色 #1B1A18 / 浅色 #F9F9FB），红绿灯仍由系统绘制。
 * 安装成功后设置 [titleBarInset]，让内容顶部预留高度避开红绿灯。
 */
fun installMacCustomTitleBar(window: Window): Boolean {
    if (!isMacOs()) return false
    return try {
        val rootPane = (window as? RootPaneContainer)?.rootPane ?: return false
        rootPane.putClientProperty("apple.awt.fullWindowContent", true)
        rootPane.putClientProperty("apple.awt.transparentTitleBar", true)
        rootPane.putClientProperty("apple.awt.windowTitleVisible", false)
        titleBarInset = MAC_TITLE_BAR_HEIGHT.dp
        true
    } catch (_: Throwable) {
        false
    }
}

/**
 * 在 Windows 上保存主窗口并让原生标题栏跟随 App 主题着色。
 * 与 macOS 的「透明融合」不同，Windows 保留原生标题栏与窗口按钮，只把底色/文字色
 * 改成与 App 背景一致，避免深色主题下出现一条刺眼的白色系统标题栏。
 *
 * 应在窗口创建后调用一次；之后主题切换由 [ApplySystemBarStyle] 重新着色。
 */
fun installWindowsTitleBar(window: Window) {
    if (!isWindows()) return
    windowsWindow = window
    applyWindowsTitleBar()
}

private fun applyWindowsTitleBar() {
    val window = windowsWindow ?: return
    // ComposeWindow 暴露 public getWindowHandle()，用反射取句柄避免编译期依赖桌面端实现。
    val handle = runCatching {
        window.javaClass.getMethod("getWindowHandle").invoke(window) as? Long
    }.getOrNull() ?: return
    runCatching {
        val dwm = Dwmapi.INSTANCE
        val hwnd = Pointer(handle)
        dwm.DwmSetWindowAttribute(
            hwnd,
            DWMWA_USE_IMMERSIVE_DARK_MODE,
            IntByReference(if (windowsDark) 1 else 0),
            4,
        )
        dwm.DwmSetWindowAttribute(
            hwnd,
            DWMWA_CAPTION_COLOR,
            IntByReference(if (windowsDark) CAPTION_DARK else CAPTION_LIGHT),
            4,
        )
        dwm.DwmSetWindowAttribute(
            hwnd,
            DWMWA_TEXT_COLOR,
            IntByReference(if (windowsDark) TEXT_DARK else TEXT_LIGHT),
            4,
        )
    }
}

internal interface Dwmapi : StdCallLibrary {
    fun DwmSetWindowAttribute(
        hwnd: Pointer,
        attribute: Int,
        value: PointerType?,
        valueSize: Int,
    ): Int

    companion object {
        val INSTANCE: Dwmapi by lazy {
            Native.load("dwmapi", Dwmapi::class.java, W32APIOptions.DEFAULT_OPTIONS)
        }
    }
}

private fun isMacOs(): Boolean {
    val os = System.getProperty("os.name")?.lowercase() ?: return false
    return os.contains("mac")
}

private fun isWindows(): Boolean {
    val os = System.getProperty("os.name")?.lowercase() ?: return false
    return os.contains("win")
}

/**
 * 通过反射调用 sun.lwawt.macosx.CPlatformWindow.setAppearance(String)，
 * 把 macOS 窗口外观应用到所有已存在的 AWT 窗口。
 * - appearance 为具体外观名：强制该外观（显式 DARK / LIGHT）。
 * - appearance 为 null：重置为系统默认外观（跟随 macOS 系统设置）。
 *
 * build.gradle.kts 已配置 `--add-opens java.desktop/sun.lwawt.macosx=ALL-UNNAMED`。
 * 若反射不可用则静默跳过。
 */
private fun applyAppearanceToExistingWindows(appearance: String?) {
    try {
        val cls = Class.forName("sun.lwawt.macosx.CPlatformWindow")
        val setAppearance = cls.getMethod("setAppearance", String::class.java)
        // getPeer() 返回未导出包的类型，通过反射取得以避免编译期模块访问错误。
        val getPeer = Component::class.java.getMethod("getPeer")
        for (w in Window.getWindows()) {
            val peer = runCatching { getPeer.invoke(w) }.getOrNull() ?: continue
            if (!cls.isInstance(peer)) continue
            runCatching { setAppearance.invoke(peer, appearance) }
        }
    } catch (_: Throwable) {
        // 反射不可用：忽略，不阻塞其它功能
    }
}
