package androidx.lifecycle

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers

/** 鸿蒙侧 androidx.lifecycle.ViewModel 兼容层。 */
open class ViewModel {
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    protected open fun onCleared() {}
}

/** 对应 androidx.lifecycle.viewModelScope 顶层扩展属性。 */
val ViewModel.viewModelScope: CoroutineScope
    get() = scope
