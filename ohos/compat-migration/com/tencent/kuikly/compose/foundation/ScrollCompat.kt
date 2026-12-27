package com.tencent.kuikly.compose.foundation

import com.tencent.kuikly.compose.ui.Modifier

class ScrollState(val value: Int = 0)

@androidx.compose.runtime.Composable
fun rememberScrollState(initial: Int = 0): ScrollState = ScrollState(initial)

/** Kuikly 滚动由原生 ScrollView 驱动，verticalScroll 兼容为 no-op。 */
fun Modifier.verticalScroll(state: ScrollState, enabled: Boolean = true): Modifier = this
fun Modifier.horizontalScroll(state: ScrollState, enabled: Boolean = true): Modifier = this
