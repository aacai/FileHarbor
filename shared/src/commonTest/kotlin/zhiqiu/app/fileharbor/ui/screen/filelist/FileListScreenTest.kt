package zhiqiu.app.fileharbor.ui.screen.filelist

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import zhiqiu.app.fileharbor.domain.model.FileInfo
import zhiqiu.app.fileharbor.domain.model.FileListState
import zhiqiu.app.fileharbor.platform.resolveTerminalCommand

/**
 * FileListScreen 纯逻辑层 UI 状态推导测试（docs/ui-test-spec.md 模式 C）。
 * 直接验证各类 decide* 纯决策函数的行为，不依赖 UI 与本地化资源，可跨平台运行。
 *
 * 涵盖：
 *  - 返回键状态机（decideBackAction）
 *  - 文本对比入口决策（decideCompareAction）
 */
class FileListScreenTest {

    // region 返回键状态机（decideBackAction）

    @Test
    fun drawerOpen_returnsCloseDrawer() {
        val r = decideBackAction(
            drawerOpen = true,
            hasSelection = true,
            canNavigateUp = true,
            lastBackPressedAt = 0L,
            now = 100L,
        )
        assertEquals(BackDecision.CloseDrawer, r)
    }

    @Test
    fun selectionTakesPriorityOverNavigateUp() {
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = true,
            canNavigateUp = true,
            lastBackPressedAt = 0L,
            now = 100L,
        )
        assertEquals(BackDecision.ClearSelection, r)
    }

    @Test
    fun navigateUpWhenNoSelection() {
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = false,
            canNavigateUp = true,
            lastBackPressedAt = 0L,
            now = 100L,
        )
        assertEquals(BackDecision.NavigateUp, r)
    }

    @Test
    fun firstPress_showsExitToast() {
        // lastBackPressedAt=0 表示从未按下，now 为真实时间戳（远大于 2000ms 窗口）
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = false,
            canNavigateUp = false,
            lastBackPressedAt = 0L,
            now = 5000L,
        )
        assertEquals(BackDecision.ShowExitToast, r)
    }

    @Test
    fun secondPressWithinWindow_finishesApp() {
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = false,
            canNavigateUp = false,
            lastBackPressedAt = 1000L,
            now = 3000L, // 2000ms 窗口内
        )
        assertEquals(BackDecision.FinishApp, r)
    }

    @Test
    fun secondPressAtExactWindowBoundary_finishesApp() {
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = false,
            canNavigateUp = false,
            lastBackPressedAt = 1000L,
            now = 3000L, // 恰好 2000ms
        )
        assertEquals(BackDecision.FinishApp, r)
    }

    @Test
    fun secondPressAfterWindow_showsToastAgain() {
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = false,
            canNavigateUp = false,
            lastBackPressedAt = 1000L,
            now = 3001L, // 超过 2000ms 窗口
        )
        assertEquals(BackDecision.ShowExitToast, r)
    }

    @Test
    fun drawerIgnoredWhenHandleDrawerFalse() {
        val r = decideBackAction(
            drawerOpen = true,
            hasSelection = false,
            canNavigateUp = true,
            lastBackPressedAt = 0L,
            now = 100L,
            handleDrawer = false,
        )
        assertEquals(BackDecision.NavigateUp, r)
    }

    @Test
    fun exitDisabledWithSelection_stillClears() {
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = true,
            canNavigateUp = false,
            lastBackPressedAt = 0L,
            now = 100L,
            handleExit = false,
        )
        assertEquals(BackDecision.ClearSelection, r)
    }

    @Test
    fun exitDisabledAndNothingToDo_ignores() {
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = false,
            canNavigateUp = false,
            lastBackPressedAt = 0L,
            now = 100L,
            handleExit = false,
        )
        assertEquals(BackDecision.Ignore, r)
    }

    @Test
    fun exitDisabledNavigatesUp() {
        val r = decideBackAction(
            drawerOpen = false,
            hasSelection = false,
            canNavigateUp = true,
            lastBackPressedAt = 0L,
            now = 100L,
            handleExit = false,
        )
        assertEquals(BackDecision.NavigateUp, r)
    }

    // endregion

    // region 文本对比入口决策（decideCompareAction）

    private val a = "/sdcard/a.txt"
    private val b = "/sdcard/b.txt"

    @Test
    fun textCompareFromRightKeepsPhysicalPaneOrder() {
        val left = FileInfo("old.txt", "/left/old.txt", 1, 0, false, "text/plain")
        val right = FileInfo("new.txt", "/right/new.txt", 1, 0, false, "text/plain")
        assertEquals(
            CompareAction(left.path, right.path),
            decideTextCompareAction(right, selectedPane(right), selectedPane(left), fromRightPanel = true),
        )
    }

    @Test
    fun textCompareExcludesDirectoriesAndBinaryFiles() {
        val text = FileInfo("old.txt", "/left/old.txt", 1, 0, false, "text/plain")
        val directory = FileInfo("folder", "/right/folder", 0, 0, true, "")
        val binary = FileInfo("photo.jpg", "/right/photo.jpg", 1, 0, false, "image/jpeg")
        assertNull(decideTextCompareAction(text, selectedPane(text), selectedPane(directory), false))
        assertNull(decideTextCompareAction(text, selectedPane(text), selectedPane(binary), false))
    }

    private fun selectedPane(file: FileInfo) = PanelState(
        fileListState = FileListState.Success(listOf(file)),
        selectedFiles = setOf(file.path),
    )

    @Test
    fun localTwoSelected_returnsCompare() {
        val r = decideCompareAction(a, setOf(a, b), emptySet())
        assertEquals(CompareAction(a, b), r)
    }

    @Test
    fun crossPanelSelected_returnsCompare() {
        val r = decideCompareAction(a, setOf(a), setOf(b))
        assertEquals(CompareAction(a, b), r)
    }

    @Test
    fun noSelection_returnsNull() {
        assertNull(decideCompareAction(a, emptySet(), emptySet()))
    }

    @Test
    fun singleLocalSelection_returnsNull() {
        assertNull(decideCompareAction(a, setOf(a), emptySet()))
    }

    @Test
    fun threeLocalSelected_returnsNull() {
        val c = "/sdcard/c.txt"
        assertNull(decideCompareAction(a, setOf(a, b, c), emptySet()))
    }

    @Test
    fun crossPanelWithExtraLocalSelection_returnsNull() {
        assertNull(decideCompareAction(a, setOf(a, b), setOf(b)))
    }

    @Test
    fun longPressUnselectedFile_returnsNull() {
        assertNull(decideCompareAction(a, setOf(b), emptySet()))
    }

    // endregion

    // region 路径面包屑拆分（splitPathForBreadcrumb）

    @Test
    fun unixPath_segmentsAndPaths() {
        val segs = splitPathForBreadcrumb("/a/b/c")
        assertEquals(
            listOf(
                BreadcrumbSegment("/", "/"),
                BreadcrumbSegment("a", "/a"),
                BreadcrumbSegment("b", "/a/b"),
                BreadcrumbSegment("c", "/a/b/c"),
            ),
            segs
        )
    }

    @Test
    fun windowsPath_driveAndSegments() {
        val segs = splitPathForBreadcrumb("C:\\a\\b")
        assertEquals(
            listOf(
                BreadcrumbSegment("C:\\", "C:\\"),
                BreadcrumbSegment("a", "C:\\a"),
                BreadcrumbSegment("b", "C:\\a\\b"),
            ),
            segs
        )
    }

    @Test
    fun rootPath_singleSegment() {
        assertEquals(listOf(BreadcrumbSegment("/", "/")), splitPathForBreadcrumb("/"))
    }

    @Test
    fun trailingSlash_ignored() {
        val segs = splitPathForBreadcrumb("/a/b/")
        assertEquals(listOf("/", "/a", "/a/b"), segs.map { it.path })
    }

    @Test
    fun ftpPath_schemeAuthorityFirstSegment() {
        val segs = splitPathForBreadcrumb("ftp://12/path")
        assertEquals(
            listOf(
                BreadcrumbSegment("ftp://12", "ftp://12"),
                BreadcrumbSegment("path", "ftp://12/path"),
            ),
            segs
        )
    }

    @Test
    fun blankPath_empty() {
        assertEquals(emptyList(), splitPathForBreadcrumb("   "))
    }

    // endregion

    // region 打开终端命令解析（resolveTerminalCommand）

    @Test
    fun mac_usesOpenTerminal() {
        assertEquals(
            listOf("open", "-a", "Terminal", "/tmp/x"),
            resolveTerminalCommand("Mac OS X", "system", "/tmp/x")
        )
    }

    @Test
    fun windows_cmd_default() {
        assertEquals(
            listOf("cmd", "/c", "start", "cmd", "/k", "cd /d C:\\x"),
            resolveTerminalCommand("Windows 10", "system", "C:\\x")
        )
    }

    @Test
    fun windows_cmd_explicit() {
        assertEquals(
            listOf("cmd", "/c", "start", "cmd", "/k", "cd /d C:\\x"),
            resolveTerminalCommand("Windows 11", "cmd", "C:\\x")
        )
    }

    @Test
    fun windows_powershell() {
        assertEquals(
            listOf("powershell", "-NoExit", "-Command", "Set-Location -Path 'C:\\x'"),
            resolveTerminalCommand("Windows 10", "powershell", "C:\\x")
        )
    }

    @Test
    fun linux_usesXTerminalEmulator() {
        assertEquals(
            listOf("x-terminal-emulator", "--working-directory", "/tmp/x"),
            resolveTerminalCommand("Linux", "system", "/tmp/x")
        )
    }

    @Test
    fun blankPath_returnsNull() {
        assertNull(resolveTerminalCommand("Linux", "system", ""))
    }

    // endregion

    // region 目录应用图标识别

    @Test
    fun appBundleNameDetection() {
        assertTrue(zhiqiu.app.fileharbor.core.util.isAppBundleName("AlgerMusicPlayer.app"))
        assertTrue(zhiqiu.app.fileharbor.core.util.isAppBundleName("APP.APP"))
        assertFalse(zhiqiu.app.fileharbor.core.util.isAppBundleName("SomeApp"))
        assertFalse(zhiqiu.app.fileharbor.core.util.isAppBundleName("readme.apk"))
    }

    @Test
    fun androidDataPackageNameExtraction() {
        assertEquals(
            "com.example.app",
            zhiqiu.app.fileharbor.core.util.packageNameFromAndroidDataPath("/sdcard/Android/data/com.example.app"),
        )
        assertEquals(
            "com.tencent.mm",
            zhiqiu.app.fileharbor.core.util.packageNameFromAndroidDataPath("/storage/emulated/0/Android/data/com.tencent.mm/files"),
        )
        assertEquals(
            "com.foo.bar",
            zhiqiu.app.fileharbor.core.util.packageNameFromAndroidDataPath("C:\\Android\\data\\com.foo.bar"),
        )
        assertNull(zhiqiu.app.fileharbor.core.util.packageNameFromAndroidDataPath("/sdcard/Download/com.example.app"))
        assertNull(zhiqiu.app.fileharbor.core.util.packageNameFromAndroidDataPath("/sdcard/Android/data/"))
        assertNull(zhiqiu.app.fileharbor.core.util.packageNameFromAndroidDataPath("/sdcard/Android/data/1bad-package"))
    }

    // endregion

    // region 单一子目录链自动深入（AutoDescendLogic）

    private fun dir(name: String) = FileInfo(name, name, 0, 0, true, "")

    @Test
    fun autoDescendWalksToInnermostDirectory() {
        val children = mapOf(
            "/root/a" to listOf(dir("/root/a/b")),
            "/root/a/b" to listOf(dir("/root/a/b/c")),
            "/root/a/b/c" to listOf(dir("/root/a/b/c/d")),
            "/root/a/b/c/d" to listOf(dir("/root/a/b/c/d/e")),
            "/root/a/b/c/d/e" to listOf(dir("/root/a/b/c/d/e/f"), dir("/root/a/b/c/d/e/g")),
        )
        assertEquals(
            "/root/a/b/c/d/e",
            AutoDescendLogic.resolve("/root/a") { children[it] ?: emptyList() },
        )
    }

    @Test
    fun autoDescendStopsAtSingleFileOrEmptyDirectory() {
        val children = mapOf(
            "/root/a" to listOf(FileInfo("x.txt", "/root/a/x.txt", 1, 0, false, "text/plain")),
            "/root/empty" to emptyList<FileInfo>(),
        )
        assertEquals("/root/a", AutoDescendLogic.resolve("/root/a") { children[it] ?: emptyList() })
        assertEquals("/root/empty", AutoDescendLogic.resolve("/root/empty") { children[it] ?: emptyList() })
    }

    @Test
    fun autoDescendStopsOnCycle() {
        val children = mapOf(
            "/root/a" to listOf(dir("/root/a/b")),
            "/root/a/b" to listOf(dir("/root/a")),
        )
        assertEquals("/root/a/b", AutoDescendLogic.resolve("/root/a") { children[it] ?: emptyList() })
    }

    @Test
    fun autoDescendSkipsVirtualAndRemotePaths() {
        assertFalse(AutoDescendLogic.isSupported("fileharbor://computer"))
        assertFalse(AutoDescendLogic.isSupported("C:\\"))
        assertFalse(AutoDescendLogic.isSupported("ftp://mount1/"))
        assertFalse(AutoDescendLogic.isSupported("content://com.android.externalstorage.documents/tree/primary"))
        assertTrue(AutoDescendLogic.isSupported("/storage/emulated/0/Download/a"))
    }

    // endregion
}
