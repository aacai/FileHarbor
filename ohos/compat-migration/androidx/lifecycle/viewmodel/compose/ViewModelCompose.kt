package androidx.lifecycle.viewmodel.compose

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel

/**
 * 鸿蒙侧 viewModel() 兼容层：Kotlin/Native 无 Java 反射，无法凭 T::class 构造。
 * 页面应通过 remember { ViewModel() } 自行持有；此处保留签名避免 import 报错。
 */
@Composable
fun <T : ViewModel> viewModel(): T =
    throw UnsupportedOperationException("viewModel<T>() requires reflection unavailable on ohosArm64; use remember { ... }")
