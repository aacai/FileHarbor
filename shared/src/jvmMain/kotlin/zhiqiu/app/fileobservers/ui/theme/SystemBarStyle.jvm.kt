package zhiqiu.app.fileobservers.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.awt.Component
import java.awt.Window
import javax.swing.RootPaneContainer

/** macOS 标题栏高度（pt/dp），与系统原生标题栏基本一致。 */
private const val MAC_TITLE_BAR_HEIGHT = 28f

/**
 * 成功启用「内容延伸进标题栏」后，Compose 内容需要预留的顶部内边距。
 * 用 mutableState 承载，安装成功后触发重组，让内容向下偏移避开红绿灯。
 */
private var titleBarInset by mutableStateOf(0.dp)

@Composable
actual fun ApplySystemBarStyle(isDark: Boolean, followSystem: Boolean) {
    if (!isMacOs()) return

    // 系统属性影响之后新创建的窗口（如各类 Dialog）。
    // followSystem 时为 "system"，由 macOS 实时驱动外观；否则强制匹配应用内选择的深浅色。
    System.setProperty(
        "apple.awt.application.appearance",
        if (followSystem) "system" else if (isDark) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua"
    )

    // 立即应用到已存在的窗口（主窗口与所有已打开的 Dialog）。
    // 这会影响原生红绿灯按钮/窗口阴影等系统绘制元素的深浅，使其与主题一致。
    val appearance = if (followSystem) null else if (isDark) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua"
    applyAppearanceToExistingWindows(appearance)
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
 * 于是标题栏颜色 = App 背景色（深色 #121212 / 浅色 #FAFAFA），红绿灯仍由系统绘制。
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

private fun isMacOs(): Boolean {
    val os = System.getProperty("os.name")?.lowercase() ?: return false
    return os.contains("mac")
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
