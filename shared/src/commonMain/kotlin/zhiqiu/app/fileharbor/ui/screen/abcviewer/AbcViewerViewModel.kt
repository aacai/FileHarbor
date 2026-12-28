package zhiqiu.app.fileharbor.ui.screen.abcviewer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import zhiqiu.app.fileharbor.core.abc.RustAbc
import zhiqiu.app.fileharbor.ui.screen.soviewer.SoViewerViewModel

private val abcJson = Json { ignoreUnknownKeys = true; isLenient = true }

data class AbcClassInfo(
    val descriptor: String,
    val methods: Int,
    val fields: Int,
    val methodNames: List<String>,
)

data class AbcMethod(
    val name: String,
    val descriptor: String,
    val itemOff: Long,
    val codeOff: Long,
    val codeLen: Long,
    val insns: Long,
)

data class AbcUiState(
    val loading: Boolean = true,
    val summary: String = "",
    val text: String = "",
    val status: String = "",
    val truncated: Boolean = false,
    val classes: List<AbcClassInfo> = emptyList(),
    val methods: List<AbcMethod> = emptyList(),
    val methodStatus: String = "",
    val error: String? = null,
    val available: Boolean = true,
)

class AbcViewerViewModel {
    var state by mutableStateOf(AbcUiState())
        private set

    /** 复用分页 Hex 编辑器做字节级定点补丁；保存后自动重算 .abc 头 Adler-32。 */
    val hexViewModel = SoViewerViewModel()

    private var currentPath = ""

    suspend fun load(path: String) {
        currentPath = path
        hexViewModel.recalcAdler32 = true
        hexViewModel.loadSoFile(path)
        state = AbcUiState(loading = true, available = RustAbc.available)
        if (!RustAbc.available) {
            state = state.copy(loading = false, error = "ABC 原生库未加载（需要 fileharbor_abc JNI 库）")
            return
        }
        val infoRaw = withContext(Dispatchers.IO) { runCatching { RustAbc.abcInfo(path) }.getOrNull() }
        val info = infoRaw?.let { runCatching { abcJson.parseToJsonElement(it).jsonObject }.getOrNull() }
        if (info == null || info["ok"]?.jsonPrimitive?.booleanOrNull != true) {
            state = state.copy(
                loading = false,
                error = info?.get("message")?.jsonPrimitive?.content ?: "无法解析 .abc 文件",
            )
            return
        }
        val classes = mutableListOf<AbcClassInfo>()
        info["classes"]?.jsonArray?.forEach { elem ->
            val o = elem.jsonObject
            val names = o["methodNames"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
            classes.add(
                AbcClassInfo(
                    descriptor = o["descriptor"]?.jsonPrimitive?.content.orEmpty(),
                    methods = o["methods"]?.jsonPrimitive?.intOrNull ?: 0,
                    fields = o["fields"]?.jsonPrimitive?.intOrNull ?: 0,
                    methodNames = names,
                )
            )
        }
        val summary = "版本 ${info["version"]?.jsonPrimitive?.content.orEmpty()} · " +
            "类 ${info["classCount"]?.jsonPrimitive?.intOrNull ?: classes.size} · " +
            "字面量数组 ${info["literalArrays"]?.jsonPrimitive?.intOrNull ?: 0}"
        state = state.copy(loading = false, summary = summary, classes = classes)
        query("")
        queryMethods("")
    }

    /** filter 为空返回方法签名清单；非空返回命中方法块。 */
    suspend fun query(filter: String) {
        if (currentPath.isEmpty()) return
        val raw = withContext(Dispatchers.IO) {
            runCatching { RustAbc.abcDisasm(currentPath, filter) }.getOrNull()
        }
        val obj = raw?.let { runCatching { abcJson.parseToJsonElement(it).jsonObject }.getOrNull() }
        if (obj == null || obj["ok"]?.jsonPrimitive?.booleanOrNull != true) {
            state = state.copy(error = obj?.get("message")?.jsonPrimitive?.content ?: "反汇编失败")
            return
        }
        val matched = obj["matched"]?.jsonPrimitive?.intOrNull ?: 0
        val truncated = obj["truncated"]?.jsonPrimitive?.booleanOrNull ?: false
        val status = if (filter.isBlank()) {
            "方法签名清单（最多 240 条）${if (truncated) " · 已截断" else ""}；输入关键词过滤，或导出完整 .pa"
        } else {
            "命中 $matched 个方法${if (truncated) " · 已截断" else ""}"
        }
        state = state.copy(
            text = obj["text"]?.jsonPrimitive?.content.orEmpty(),
            status = status,
            truncated = truncated,
            error = null,
        )
    }

    /** 方法偏移清单：codeOff 即原始字节码起始文件偏移，点击可联动定位 Hex。 */
    suspend fun queryMethods(filter: String) {
        if (currentPath.isEmpty()) return
        val raw = withContext(Dispatchers.IO) {
            runCatching { RustAbc.abcMethods(currentPath, filter) }.getOrNull()
        }
        val obj = raw?.let { runCatching { abcJson.parseToJsonElement(it).jsonObject }.getOrNull() }
        if (obj == null || obj["ok"]?.jsonPrimitive?.booleanOrNull != true) {
            state = state.copy(methodStatus = obj?.get("message")?.jsonPrimitive?.content ?: "读取方法偏移失败")
            return
        }
        val methods = mutableListOf<AbcMethod>()
        obj["methods"]?.jsonArray?.forEach { elem ->
            val o = elem.jsonObject
            methods.add(
                AbcMethod(
                    name = o["name"]?.jsonPrimitive?.content.orEmpty(),
                    descriptor = o["descriptor"]?.jsonPrimitive?.content.orEmpty(),
                    itemOff = o["itemOff"]?.jsonPrimitive?.longOrNull ?: 0L,
                    codeOff = o["codeOff"]?.jsonPrimitive?.longOrNull ?: 0L,
                    codeLen = o["codeLen"]?.jsonPrimitive?.longOrNull ?: 0L,
                    insns = o["insns"]?.jsonPrimitive?.longOrNull ?: 0L,
                )
            )
        }
        val truncated = obj["truncated"]?.jsonPrimitive?.booleanOrNull ?: false
        state = state.copy(
            methods = methods,
            methodStatus = "${methods.size} 个方法${if (truncated) " · 已截断" else ""}；点选跳转字节码起始偏移",
        )
    }

    fun jumpToAddress(address: Long) {
        hexViewModel.navigateToAddress(address)
    }

    fun exportPa(outPath: String): String {
        if (!RustAbc.available) return "ABC 原生库未加载"
        return runCatching {
            val obj = abcJson.parseToJsonElement(RustAbc.abcExport(currentPath, outPath)).jsonObject
            if (obj["ok"]?.jsonPrimitive?.booleanOrNull == true) {
                "已导出 $outPath（${obj["bytes"]?.jsonPrimitive?.intOrNull ?: 0} 字节）"
            } else {
                "导出失败：${obj["message"]?.jsonPrimitive?.content.orEmpty()}"
            }
        }.getOrDefault("导出失败")
    }

    /** 仅保留 pandasm 往返作为实验入口；字节级等价修改请走 Hex 定点补丁。 */
    fun assemble(paPath: String, outPath: String): String {
        if (!RustAbc.available) return "ABC 原生库未加载"
        return runCatching {
            val obj = abcJson.parseToJsonElement(RustAbc.abcAssemble(paPath, outPath)).jsonObject
            if (obj["ok"]?.jsonPrimitive?.booleanOrNull == true) {
                "已回汇编 $outPath（${obj["bytes"]?.jsonPrimitive?.intOrNull ?: 0} 字节；非字节等价，仅实验）"
            } else {
                "回汇编失败：${obj["message"]?.jsonPrimitive?.content.orEmpty()}（需先导出完整 .pa）"
            }
        }.getOrDefault("回汇编失败")
    }

    /** 字节级定点补丁，只改目标字节与 Adler-32；outPath 为空表示原地写回。 */
    fun patch(patches: String, outPath: String = ""): String {
        if (!RustAbc.available) return "ABC 原生库未加载"
        return runCatching {
            val obj = abcJson.parseToJsonElement(RustAbc.abcPatch(currentPath, patches, outPath)).jsonObject
            if (obj["ok"]?.jsonPrimitive?.booleanOrNull == true) {
                "已补丁 ${obj["patched"]?.jsonPrimitive?.intOrNull ?: 0} 字节 · 校验和 ${obj["checksum"]?.jsonPrimitive?.content.orEmpty()}"
            } else {
                "补丁失败：${obj["message"]?.jsonPrimitive?.content.orEmpty()}"
            }
        }.getOrDefault("补丁失败")
    }
}
