package zhiqiu.app.fileobservers

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.Composable

@Composable
fun TestRes() {
    val cancel = stringResource(Res.string.cancel)
    println(cancel)
}