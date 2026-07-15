package zhiqiu.app.fileobservers.ui.screen.nativeeditor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import zhiqiu.app.fileobservers.getPlatform
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.ui.screen.nativeeditor.*
import kotlin.time.TimeSource

data class PerformanceMetrics(
    val lineCount: Int = 0,
    val ioTimeMs: Long = 0,
    val parseTimeMs: Long = 0,
    val highlightTimeMs: Long = 0,
    val totalLoadTimeMs: Long = 0,
    val avgFrameTimeMs: Double = 0.0,
)

@Composable
internal fun PerformancePanel(
    metrics: PerformanceMetrics,
    theme: EditorTheme,
    modifier: Modifier = Modifier,
) {
    // 直接按平台判定：移动端（Android）一律只显示「P」标记，避免完整单词挤占窄屏；
    // desktop 宽屏显示完整指标。BoxWithConstraints/LocalConfiguration 在编辑器无限约束下取不到真实宽度，故用平台。
    val isCompact = getPlatform().name.startsWith("Android")
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(theme.background),
    ) {
        if (isCompact) {
            // 窄屏（移动端）空间有限：仅以单个「P」标记性能面板存在，避免裁切/横滑干扰编辑
            Text(
                text = "P",
                style =
                    TextStyle(
                        color = theme.lineNumber,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        } else {
            Row(
                modifier =
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val labelStyle =
                    TextStyle(
                        color = theme.lineNumber,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                val valueStyle =
                    TextStyle(
                        color = theme.foreground,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )

                Text("Lines: ${metrics.lineCount}", style = labelStyle, maxLines = 1)
                Text("IO: ${metrics.ioTimeMs}ms", style = labelStyle, maxLines = 1)
                Text("Parse: ${metrics.parseTimeMs}ms", style = labelStyle, maxLines = 1)
                Text("Highlight: ${metrics.highlightTimeMs}ms", style = labelStyle, maxLines = 1)
                Text("Total: ${metrics.totalLoadTimeMs}ms", style = labelStyle, maxLines = 1)
            }
        }
    }
}

/**
 * 从 URL 下载源码文件并返回文件内容。
 * 使用 Ktor HttpClient（项目已有依赖）。
 */
suspend fun downloadSourceFile(url: String): Result<String> =
    withContext(Dispatchers.IO) {
        try {
            val client = HttpClient(CIO)
            val response = client.get(url)
            val body = response.bodyAsText()
            client.close()
            Result.success(body)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

/**
 * 测量加载大文件的性能指标。
 */
suspend fun measureLoadPerformance(
    url: String,
    language: EditorLanguage = EditorLanguage.PlainText,
): Pair<String?, PerformanceMetrics> {
    val totalStart = TimeSource.Monotonic.markNow()

    // IO 下载
    val ioStart = TimeSource.Monotonic.markNow()
    val result = downloadSourceFile(url)
    val ioEnd = ioStart.elapsedNow()

    if (result.isFailure) return null to PerformanceMetrics()

    val content = result.getOrThrow()
    val ioTime = ioEnd.inWholeMilliseconds

    // 行分割
    val parseStart = TimeSource.Monotonic.markNow()
    val lines = content.split("\n")
    val parseEnd = parseStart.elapsedNow()
    val parseTime = parseEnd.inWholeMilliseconds

    // 语法高亮（按实际语言，而非硬编码 Java）
    val highlightStart = TimeSource.Monotonic.markNow()
    val highlighter = RegexSyntaxHighlighter(HighlightRules.forLanguage(language))
    var prevState: HighlightState? = highlighter.initial()
    for (line in lines) {
        val (_, newState) = highlighter.tokenize(line, prevState)
        prevState = newState
    }
    val highlightEnd = highlightStart.elapsedNow()
    val highlightTime = highlightEnd.inWholeMilliseconds

    val totalTime = totalStart.elapsedNow().inWholeMilliseconds

    return content to
        PerformanceMetrics(
            lineCount = lines.size,
            ioTimeMs = ioTime,
            parseTimeMs = parseTime,
            highlightTimeMs = highlightTime,
            totalLoadTimeMs = totalTime,
        )
}
