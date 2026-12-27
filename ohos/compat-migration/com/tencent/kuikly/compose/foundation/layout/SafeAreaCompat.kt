package com.tencent.kuikly.compose.foundation.layout

import com.tencent.kuikly.compose.ui.Modifier

/** 安全区由鸿蒙原生处理，这些 padding 兼容为 no-op。 */
fun Modifier.imePadding(): Modifier = this
fun Modifier.navigationBarsPadding(): Modifier = this
fun Modifier.statusBarsPadding(): Modifier = this
fun Modifier.safeDrawingPadding(): Modifier = this
fun Modifier.safeContentPadding(): Modifier = this
fun Modifier.systemBarsPadding(): Modifier = this
