package zhiqiu.app.fileobservers.ui.screen.nativeeditor.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineExceptionHandler

/**
 * 全局崩溃状态：跨界面共享的「当前未捕获异常」。
 *
 * - [crash] 为 Compose 可观察状态，任何界面（或协程）上报异常后，[RootCrashBoundary] 弹出对话框展示。
 * - [handler] 是可直接挂到协程上下文的 [CoroutineExceptionHandler]，让原本会被静默吞掉的协程异常也被捕获。
 *
 * 说明：Compose 不支持「组合期错误边界」（编译器禁止在 try 块内调用组合函数），
 * 因此组合 / 重组期间的硬崩溃本机制无法捕获；兜底发生在协程 / ViewModel 层，
 * 把异常通过 [report] 上报，再由 [RootCrashBoundary] 以对话框展示。
 */
internal object GlobalCrashState {
    private val _crash = mutableStateOf<Throwable?>(null)
    val crash: State<Throwable?> = _crash

    fun report(t: Throwable) {
        _crash.value = t
    }

    fun clear() {
        _crash.value = null
    }

    /** 可挂到协程上下文的未捕获异常处理：把异常上报到全局崩溃状态。 */
    val handler =
        CoroutineExceptionHandler { _, throwable ->
            // 仅处理非取消异常；取消属正常流程，不应展示错误页
            if (throwable !is kotlinx.coroutines.CancellationException) {
                report(throwable)
            }
        }
}

/**
 * 根崩溃边界：包裹整个应用的导航内容，使协程 / 事件层抛出的未捕获异常
 * （经 [GlobalCrashState.report] / [GlobalCrashState.handler] 上报）以**对话框**展示，
 * 不再整屏跳转。内容始终保留在背后，关闭对话框即恢复。
 */
@Composable
internal fun RootCrashBoundary(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val crash by GlobalCrashState.crash

    androidx.compose.foundation.layout.Box(modifier = modifier) {
        content()
    }

    if (crash != null) {
        CrashDialog(
            error = crash!!,
            onRetry = { GlobalCrashState.clear() },
            onDismiss = { GlobalCrashState.clear() },
        )
    }
}

/**
 * 崩溃对话框：展示异常类型 / 消息 / 完整堆栈（等宽字体、可滚动），并提供复制按钮。
 * 不整屏替换，仅浮层提示，关闭即回到原界面。
 */
@Composable
private fun CrashDialog(
    error: Throwable,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current

    val errorText =
        remember(error) {
            buildString {
                append("编辑器在运行时遇到了未捕获的异常，已被错误边界拦截，未导致闪退。\n\n")
                append("异常类型: ${error::class.qualifiedName}\n")
                append("异常消息: ${error.message ?: "（无）"}\n\n")
                append("堆栈信息:\n")
                append(error.stackTraceToString())
            }
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { clipboard.setText(AnnotatedString(errorText)) },
            ) { Text("复制错误信息") }
        },
        dismissButton = {
            TextButton(onClick = onRetry) { Text("重试") }
        },
        title = { Text("编辑器崩溃") },
        text = {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = errorText,
                    style =
                        MaterialTheme.typography.bodySmall
                            .copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
