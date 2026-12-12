package zhiqiu.app.fileharbor.ui.screen.dexviewer

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertTrue
import zhiqiu.app.fileharbor.core.util.DexClassInfo
import zhiqiu.app.fileharbor.core.util.DexParser
import zhiqiu.app.fileharbor.ui.screen.dexviewer.components.PackageTreeView
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@OptIn(ExperimentalTestApi::class)
class PackageTreeViewTest {
    @Test
    fun classesWithoutPackageAppearAfterPackageBranches() = runComposeUiTest {
        val tree = DexParser.buildPackageTree(listOf(
            dexClass("LStandalone;"),
            dexClass("Lsample/Packaged;"),
        ))
        setContent {
            OinkTheme {
                PackageTreeView(node = tree, onClassSelected = {}, expandedPaths = setOf("sample"))
            }
        }

        val packaged = onNodeWithText("Packaged.class").fetchSemanticsNode().boundsInRoot
        val standalone = onNodeWithText("Standalone.class").fetchSemanticsNode().boundsInRoot
        assertTrue(packaged.bottom <= standalone.top)
    }

    private fun dexClass(descriptor: String) = DexClassInfo(
        name = descriptor,
        fullName = descriptor,
        superClass = null,
        interfaces = emptyList(),
        access = 0,
        fields = emptyList(),
        methods = emptyList(),
    )
}
