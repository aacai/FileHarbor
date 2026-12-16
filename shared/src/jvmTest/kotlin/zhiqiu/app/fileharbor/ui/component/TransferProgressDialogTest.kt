package zhiqiu.app.fileharbor.ui.component

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@OptIn(ExperimentalTestApi::class)
class TransferProgressDialogTest {
    @Test
    fun showsSpeedWhenTotalSizeIsUnknown() = runComposeUiTest {
        setContent {
            OinkTheme {
                ProgressLoadingDialog(title = "Copying", message = "Folder", speed = "4.2 MB/s")
            }
        }
        onNodeWithText("4.2 MB/s").assertIsDisplayed()
    }
}
