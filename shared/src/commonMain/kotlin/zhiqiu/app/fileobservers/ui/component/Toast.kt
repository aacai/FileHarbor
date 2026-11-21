package zhiqiu.app.fileobservers.ui.component

import androidx.compose.runtime.Composable
import zhiqiu.applewidgets.kmp.oink.overlay.OinkToastState

/** 全应用共用的吐司状态，渲染交给 OinkToastHost。 */
object AppToast {
    val state = OinkToastState()
}

typealias CustomToastState = OinkToastState

@Composable
fun rememberCustomToastState(): OinkToastState = AppToast.state
