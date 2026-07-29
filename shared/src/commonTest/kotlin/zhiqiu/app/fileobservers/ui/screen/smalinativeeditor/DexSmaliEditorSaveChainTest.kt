package zhiqiu.app.fileobservers.ui.screen.smalinativeeditor

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexEditSession
import zhiqiu.app.fileobservers.ui.screen.dexviewer.DexViewerViewModel

/**
 * 回归测试：修复「编辑 smali 后退出 DexViewer 不弹保存对话框」与「编辑器缺失 Ctrl+S/Z 等快捷键」。
 *
 * 核心不变量：只有当编辑器显式保存（触发 DexEditSession.notifyModified）后，
 * DexViewerViewModel 才会把该 dex 标记为 modified，退出 DexViewer 时才会弹「写回 APK」对话框。
 * Ctrl+S 正是这条链路的入口；之前因 SmaliNativeEditorScreen 未接入 Ctrl+S，链路从未触发。
 */
class DexSmaliEditorSaveChainTest {

    @AfterTest
    fun tearDown() {
        // DexEditSession 是单例，测试间需清理回调避免相互污染
        DexEditSession.onDexModified = null
    }

    @Test
    fun dexEditSession_notifyModified_invokesRegisteredCallback() {
        var captured: String? = null
        DexEditSession.onDexModified = { captured = it }
        DexEditSession.notifyModified("/data/app/classes.dex")
        assertEquals("/data/app/classes.dex", captured)
    }

    @Test
    fun dexViewerViewModel_markDexModified_setsHasModifications() {
        val vm = DexViewerViewModel()
        assertFalse(vm.hasModifications())

        vm.markDexModified("/data/app/classes.dex")

        assertTrue(vm.hasModifications())
        assertEquals(setOf("/data/app/classes.dex"), vm.state.value.modifiedDexFiles)
    }

    @Test
    fun editorSaveMarksDexViewerModified_isTheRegressionGuard() {
        val vm = DexViewerViewModel()
        assertFalse(vm.hasModifications())

        // 模拟 SmaliNativeEditorScreen.saveSmaliToDex 成功后写入 DexEditSession 的桥接，
        // 与 DexViewerScreen.DisposableEffect 中注册的逻辑一致
        DexEditSession.onDexModified = { vm.markDexModified(it) }
        DexEditSession.notifyModified("/data/app/classes.dex")

        // 此断言成立，则退出 DexViewer 时 rememberUnsavedExitHandler 会弹「写回 APK」对话框
        assertTrue(vm.hasModifications())
    }

    @Test
    fun dexViewerViewModel_markSamePathTwice_doesNotDuplicate() {
        val vm = DexViewerViewModel()
        vm.markDexModified("/a.dex")
        vm.markDexModified("/a.dex")
        assertEquals(setOf("/a.dex"), vm.state.value.modifiedDexFiles)
    }

    @Test
    fun resolveSmaliEditorKeyAction_mapsShortcuts() {
        val cases = listOf(
            Triple(Key.S, false, SmaliEditorKeyAction.Save),
            Triple(Key.Z, false, SmaliEditorKeyAction.Undo),
            Triple(Key.Z, true, SmaliEditorKeyAction.Redo),   // Ctrl+Shift+Z
            Triple(Key.Y, false, SmaliEditorKeyAction.Redo),  // Ctrl+Y
            Triple(Key.A, false, SmaliEditorKeyAction.SelectAll),
            Triple(Key.F, false, SmaliEditorKeyAction.OpenSearch),
            Triple(Key.G, false, SmaliEditorKeyAction.GotoLine),
            Triple(Key.W, false, SmaliEditorKeyAction.ToggleWordWrap),
        )
        for ((key, shift, expected) in cases) {
            val actual = resolveSmaliEditorKeyAction(
                key = key,
                ctrlOrMetaDown = true,
                shiftDown = shift,
                type = KeyEventType.KeyDown,
            )
            assertEquals(expected, actual, "key=$key shift=$shift")
        }
    }

    @Test
    fun resolveSmaliEditorKeyAction_escapeRequestsBack() {
        val actual = resolveSmaliEditorKeyAction(
            key = Key.Escape,
            ctrlOrMetaDown = false,
            shiftDown = false,
            type = KeyEventType.KeyDown,
        )
        assertEquals(SmaliEditorKeyAction.RequestBack, actual)
    }

    @Test
    fun resolveSmaliEditorKeyAction_plainKeyAndKeyUp_areNone() {
        assertEquals(
            SmaliEditorKeyAction.None,
            resolveSmaliEditorKeyAction(Key.S, ctrlOrMetaDown = false, shiftDown = false, type = KeyEventType.KeyDown),
        )
        assertEquals(
            SmaliEditorKeyAction.None,
            resolveSmaliEditorKeyAction(Key.S, ctrlOrMetaDown = true, shiftDown = false, type = KeyEventType.KeyUp),
        )
        // 剪贴板快捷键不在此拦截，交由编辑器内部处理
        assertEquals(
            SmaliEditorKeyAction.None,
            resolveSmaliEditorKeyAction(Key.C, ctrlOrMetaDown = true, shiftDown = false, type = KeyEventType.KeyDown),
        )
    }
}
