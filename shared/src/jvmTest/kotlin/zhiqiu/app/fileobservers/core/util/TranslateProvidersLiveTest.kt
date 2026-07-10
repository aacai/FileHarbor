package zhiqiu.app.fileobservers.core.util

import kotlin.system.measureTimeMillis
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * 真实联网测试：直接请求各供应商的真实端点，验证接口可用性。
 * 放在 jvmTest（仅 JVM 执行），不影响其他平台编译，也不依赖任何 mock。
 *
 * 注意：此测试会发起真实网络请求，需联网运行；断网或所有供应商不可达时会失败。
 */
class TranslateProvidersLiveTest {

    @Test
    fun liveTranslate_allProviders() = runBlocking {
        val text = "Hello world"
        val from = "en"
        val to = "zh"

        val report = buildString {
            appendLine("=== 真实翻译接口可用性报告 ===")
            val rows = TranslateProviders.all.map { provider ->
                var result: Result<String>? = null
                val elapsed = measureTimeMillis { result = provider.translate(text, from, to) }
                provider to (result!! to elapsed)
            }
            rows.forEach { (provider, pair) ->
                val (res, ms) = pair
                val status = if (res.isSuccess) {
                    "OK  -> \"${res.getOrNull()}\""
                } else {
                    "FAIL-> ${res.exceptionOrNull()?.message?.lineSequence()?.first() ?: "unknown"}"
                }
                appendLine("  [${provider.id}] ${provider.displayName.padEnd(14)} $status (${ms}ms)")
            }
            appendLine("================================")
        }

        println(report)

        val autoRow = TranslateProviders.all.first { it.id == "auto" }
        val autoResult = autoRow.translate(text, from, to)
        assertTrue(
            autoResult.isSuccess,
            "Auto 模式应至少有一个供应商可用（多端点+跨供应商回退）。\n$report"
        )
    }
}
