package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.runtime.Composable

/**
 * 录音权限请求：返回一个触发请求的 lambda，结果通过 [onResult] 回调。
 * Android 走运行时权限；桌面端直接返回 true。
 */
@Composable
expect fun rememberAudioRecordPermission(onResult: (Boolean) -> Unit): () -> Unit
