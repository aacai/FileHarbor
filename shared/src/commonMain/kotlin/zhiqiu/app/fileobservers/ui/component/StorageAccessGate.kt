package zhiqiu.app.fileobservers.ui.component

import androidx.compose.runtime.Composable

/**
 * Android：未取得可浏览存储权限时，先展示授权原因，再发起 SAF / 全部文件访问。
 * 其它平台直接渲染 [content]。
 */
@Composable
expect fun StorageAccessGate(content: @Composable () -> Unit)
