package zhiqiu.app.fileharbor.crash
import zhiqiu.app.fileharbor.currentTimeMillis

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import java.io.File
import zhiqiu.app.fileharbor.getPlatform
import zhiqiu.app.fileharbor.getTempDir
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.AppToast
import zhiqiu.app.fileharbor.ui.component.DialogPrimaryButton
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextField

expect fun installCrashHandler()

object CrashReport {
    @Volatile
    var context: String = "应用启动"
        private set

    private val reportFile: File
        get() = File(getTempDir(), ".fileharbor_last_crash.txt")

    fun setContext(value: String) {
        context = value
    }

    fun hasPending(): Boolean = runCatching { reportFile.exists() && reportFile.length() > 0 }.getOrDefault(false)

    fun readPending(): String = runCatching {
        if (reportFile.exists()) reportFile.readText() else ""
    }.getOrDefault("")

    fun clear() {
        runCatching { if (reportFile.exists()) reportFile.delete() }
    }

    fun record(thread: Thread, throwable: Throwable) {
        val text = buildString {
            appendLine("FileHarbor 崩溃报告")
            appendLine("时间: ${currentTimeMillis()}")
            appendLine("平台: ${getPlatform().name}")
            appendLine("线程: ${thread.name}")
            appendLine("最近操作: $context")
            appendLine("异常: ${throwable.javaClass.name}: ${throwable.message}")
            appendLine()
            appendLine("堆栈:")
            throwable.stackTrace.forEach { appendLine("  at $it") }
            var cause = throwable.cause
            while (cause != null) {
                appendLine()
                appendLine("Caused by: ${cause.javaClass.name}: ${cause.message}")
                cause.stackTrace.forEach { appendLine("  at $it") }
                cause = cause.cause
            }
        }
        runCatching {
            reportFile.parentFile?.mkdirs()
            reportFile.writeText(text)
        }
    }
}

@Composable
fun CrashReportDialog(onDismiss: () -> Unit) {
    val report = CrashReport.readPending()
    val clipboard = LocalClipboardManager.current
    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle("应用上次异常退出") },
        buttons = {
            DialogTextButton(label = "关闭", onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            DialogPrimaryButton(
                label = "复制报告",
                onClick = {
                    clipboard.setText(AnnotatedString(report))
                    AppToast.state.show("崩溃报告已复制")
                },
                enabled = report.isNotBlank(),
            )
        }
    ) {
        OutlinedTextField(
            value = report,
            onValueChange = {},
            readOnly = true,
            singleLine = false,
            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}
