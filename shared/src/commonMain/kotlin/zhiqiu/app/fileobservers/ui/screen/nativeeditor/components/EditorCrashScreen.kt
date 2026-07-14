package zhiqiu.app.fileobservers.ui.screen.nativeeditor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.*

/**
 * 全局崩溃状态：跨界面共享的「当前未捕获异常」。
 *
 * - [crash] 为 Compose 可观察状态，任何界面（或协程）上报异常后，[RootCrashBoundary] 整屏切到错误页。
 * - [handler] 是可直接挂到协程上下文的 [CoroutineExceptionHandler]，让原本会被静默吞掉的协程异常也被捕获并展示。
 *
 * 说明：Compose 不支持类似 React 的「组合期错误边界」（编译器禁止在 try 块内调用组合函数），
 * 因此组合 / 重组期间的硬崩溃本机制**无法**捕获；真正的兜底发生在「协程 / ViewModel」层——
 * 把异常通过 [report] 上报，再由 [RootCrashBoundary] 展示错误页。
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
 * 根崩溃边界：包裹整个应用的导航内容，使任意界面在**协程 / 事件层**抛出的未捕获异常
 * （经 [GlobalCrashState.report] / [GlobalCrashState.handler] 上报）都会整屏跳到 [EditorErrorPage]。
 *
 * 注意：Compose 编译器禁止在 try 块内调用组合函数，无法在组合期直接 catch。
 * 因此本边界通过监听 [GlobalCrashState.crash] 状态来切换错误页，而不是包裹 [content] 于 try 中。
 *
 * @param onBack 返回回调（通常传 `navigator.pop`）；为 null 时错误页不显示返回按钮。
 */
@Composable
internal fun RootCrashBoundary(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val crash by GlobalCrashState.crash

    if (crash != null) {
        EditorErrorPage(
            error = crash!!,
            modifier = modifier.fillMaxSize(),
            onBack = onBack,
            onRetry = { GlobalCrashState.clear() },
        )
    } else {
        content()
    }
}

/**
 * 专门的错误捕捉页面。
 *
 * 能力：
 * - 展示崩溃的异常类型 / 消息 / 完整堆栈（等宽字体，可滚动）
 * - 右上角 + 底部均提供「复制错误信息」按钮（写入系统剪贴板，方便反馈给开发者）
 * - 可选返回 / 重试回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorErrorPage(
    error: Throwable,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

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

    fun copyError() {
        clipboard.setText(AnnotatedString(errorText))
        scope.launch { snackbarHostState.showSnackbar("已复制错误信息") }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "编辑器崩溃",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { copyError() }) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = "复制错误信息",
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor =
                            MaterialTheme.colorScheme.errorContainer,
                        titleContentColor =
                            MaterialTheme.colorScheme.onErrorContainer,
                        navigationIconContentColor =
                            MaterialTheme.colorScheme.onErrorContainer,
                        actionIconContentColor =
                            MaterialTheme.colorScheme.onErrorContainer,
                    ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
        ) {
            Text(
                text =
                    "以下是崩溃信息，可点击右上角或下方按钮复制后反馈给开发者。若问题可复现，可点击「重试」重新加载。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                Text(
                    text = errorText,
                    style =
                        MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { copyError() }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("复制错误信息")
                }
                if (onRetry != null) {
                    OutlinedButton(onClick = onRetry) { Text("重试") }
                }
            }
        }
    }
}
