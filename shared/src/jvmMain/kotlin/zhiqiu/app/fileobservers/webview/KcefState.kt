package zhiqiu.app.fileobservers.webview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object KcefState {
    var isInitialized: Boolean by mutableStateOf(false)
        private set
    var isFailed: Boolean by mutableStateOf(false)
        private set

    fun onInitialized() {
        isInitialized = true
        isFailed = false
    }

    fun onFailed() {
        isInitialized = false
        isFailed = true
    }
}
