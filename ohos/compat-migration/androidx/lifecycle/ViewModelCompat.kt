package androidx.lifecycle

import com.tencent.kuikly.lifecycle.viewmodel.ViewModel as KuiklyViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers

/** 鸿蒙侧 androidx.lifecycle.ViewModel 兼容层，桥接 Kuikly ViewModel。 */
open class ViewModel : KuiklyViewModel() {
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

/** 对应 androidx.lifecycle.viewModelScope 顶层扩展属性。 */
val ViewModel.viewModelScope: CoroutineScope
    get() = scope
