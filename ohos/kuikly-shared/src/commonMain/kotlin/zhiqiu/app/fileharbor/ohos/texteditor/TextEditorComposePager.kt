package zhiqiu.app.fileharbor.ohos.texteditor

import zhiqiu.app.fileharbor.ohos.OhosTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.ComposeContainer
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.foundation.layout.Arrangement
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.Column
import com.tencent.kuikly.compose.foundation.layout.Row
import com.tencent.kuikly.compose.foundation.layout.Spacer
import com.tencent.kuikly.compose.foundation.layout.fillMaxSize
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.foundation.layout.height
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.layout.size
import com.tencent.kuikly.compose.foundation.layout.width
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.foundation.lazy.items
import zhiqiu.app.fileharbor.ohos.Text
import zhiqiu.app.fileharbor.ohos.TextField
import com.tencent.kuikly.compose.setContent
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.text.TextStyle
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp
import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.nvi.serialization.json.JSONObject
import zhiqiu.app.fileharbor.ohos.crypto.CryptoNativeModule
import zhiqiu.app.fileharbor.ohos.filemanager.FileManagerNativeModule
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.VectorIcon

/** 鸿蒙端文本查看/编辑页：复用 KRFileManagerModule 的 readText / writeText 真读写。 */
@Page("fileharbor_text_editor", supportInLocal = true)
class TextEditorComposePager : ComposeContainer() {
    override fun createExternalModules() = super.createExternalModules().orEmpty() + mapOf(
        FileManagerNativeModule.MODULE_NAME to FileManagerNativeModule(),
        CryptoNativeModule.MODULE_NAME to CryptoNativeModule(),
    )


    private var previewName = ""
    private var filePath by mutableStateOf("")
    private var content by mutableStateOf("")
    private var status by mutableStateOf("")
    private var loading by mutableStateOf(true)
    private var initialized by mutableStateOf(false)
    private var showCryptoDialog by mutableStateOf(false)
    private var passphrase by mutableStateOf("")
    private var highlightMode by mutableStateOf(true)

    private fun module(): FileManagerNativeModule? =
        runCatching { acquireModule<FileManagerNativeModule>(FileManagerNativeModule.MODULE_NAME) }.getOrNull()

    private fun cryptoModule(): CryptoNativeModule? =
        runCatching { acquireModule<CryptoNativeModule>(CryptoNativeModule.MODULE_NAME) }.getOrNull()

    override fun willInit() {
        super.willInit()
        // 从路由参数取文件路径
        previewName = pagerData.params?.optString("previewName").orEmpty()
        filePath = runCatching {
            pagerData.params?.optString("path").orEmpty()
        }.getOrDefault("")
        setContent {
            LaunchedEffect(initialized) {
                if (!initialized) {
                    var retry = 0
                    while (module() == null && retry < 40) {
                        kotlinx.coroutines.delay(50)
                        retry++
                    }
                    initialized = true
                    load()
                }
            }
            EditorScreen()
        }
    }

    private fun load() {
        val m = module()
        if (m == null) {
            status = "文件模块未就绪"
            loading = false
            return
        }
        if (filePath.isEmpty()) {
            status = "未指定文件路径"
            loading = false
            return
        }
        m.readText(filePath) { raw ->
            val obj = raw
            if (obj?.optBoolean("ok") == true) {
                content = obj.optString("text")
                status = "已读取 ${content.length} 字符"
            } else {
                status = obj?.optString("message") ?: "读取失败"
            }
            loading = false
        }
    }

    private fun save() {
        val m = module() ?: run { status = "文件模块未就绪"; return }
        if (filePath.isEmpty()) { status = "未指定文件路径"; return }
        m.writeText(filePath, content) { raw ->
            val obj = raw
            status = if (obj?.optBoolean("ok") == true) {
                "已保存"
            } else {
                obj?.optString("message") ?: "保存失败"
            }
        }
    }

    private fun back() {
        acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
    }

    /** 用原生 AES-256-GCM 加密当前笔记：密钥 = SHA-256(口令)，随机 12 字节 IV，格式 ENC1:<iv>.<cipher>。 */
    private fun encryptNote() {
        val crypto = cryptoModule()
        if (crypto == null) { status = "加密模块未就绪"; return }
        if (passphrase.isEmpty()) { status = "请输入加密口令"; return }
        if (content.startsWith("ENC1:")) { status = "内容已是密文"; return }
        val passB64 = java.io.File.encodeBase64(passphrase.encodeToByteArray())
        crypto.sha256(passB64) { keyRaw ->
            val keyB64 = keyRaw?.optString("base64").orEmpty()
            if (keyB64.isEmpty() || keyRaw?.optBoolean("ok") != true) {
                status = "派生密钥失败"
                return@sha256
            }
            crypto.randomBytes(12) { ivRaw ->
                val ivB64 = ivRaw?.optString("base64").orEmpty()
                if (ivB64.isEmpty() || ivRaw?.optBoolean("ok") != true) {
                    status = "生成随机 IV 失败"
                    return@randomBytes
                }
                val plainB64 = java.io.File.encodeBase64(content.encodeToByteArray())
                crypto.aesGcmEncrypt(keyB64, ivB64, plainB64) { encRaw ->
                    val cipherB64 = encRaw?.optString("base64").orEmpty()
                    if (encRaw?.optBoolean("ok") == true && cipherB64.isNotEmpty()) {
                        content = "ENC1:$ivB64.$cipherB64"
                        status = "已用 AES-256-GCM 加密"
                        showCryptoDialog = false
                    } else {
                        status = encRaw?.optString("message") ?: "加密失败"
                    }
                }
            }
        }
    }

    /** 解密 ENC1:<iv>.<cipher> 格式的笔记。 */
    private fun decryptNote() {
        val crypto = cryptoModule()
        if (crypto == null) { status = "加密模块未就绪"; return }
        if (!content.startsWith("ENC1:")) { status = "内容不是 ENC1 密文"; return }
        val body = content.removePrefix("ENC1:")
        val dot = body.indexOf('.')
        if (dot <= 0 || dot >= body.length - 1) { status = "密文格式错误"; return }
        if (passphrase.isEmpty()) { status = "请输入解密口令"; return }
        val ivB64 = body.substring(0, dot)
        val cipherB64 = body.substring(dot + 1)
        val passB64 = java.io.File.encodeBase64(passphrase.encodeToByteArray())
        crypto.sha256(passB64) { keyRaw ->
            val keyB64 = keyRaw?.optString("base64").orEmpty()
            if (keyB64.isEmpty() || keyRaw?.optBoolean("ok") != true) {
                status = "派生密钥失败"
                return@sha256
            }
            crypto.aesGcmDecrypt(keyB64, ivB64, cipherB64) { decRaw ->
                val plainB64 = decRaw?.optString("base64").orEmpty()
                if (decRaw?.optBoolean("ok") == true && plainB64.isNotEmpty()) {
                    content = runCatching {
                        java.io.File.decodeBase64(plainB64).decodeToString()
                    }.getOrDefault("")
                    status = "已解密"
                    showCryptoDialog = false
                } else {
                    status = decRaw?.optString("message") ?: "解密失败（口令错误或数据损坏）"
                }
            }
        }
    }

    @Composable
    private fun EditorScreen() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OhosTheme.colors.bg),
        ) {
            // 顶栏：返回 + 文件名 + 保存
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OhosTheme.colors.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clickable { back() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VectorIcon(VectorGlyphs.ChevronLeft, OhosTheme.colors.accent, Modifier.size(16.dp))
                        Text("返回", color = OhosTheme.colors.accent, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.width(8.dp))
                VectorIcon(VectorGlyphs.File, OhosTheme.colors.text2, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = previewName.ifEmpty { filePath.substringAfterLast('/').ifEmpty { "文本编辑" } },
                    color = OhosTheme.colors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (previewName.isEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(OhosTheme.colors.well, RoundedCornerShape(8.dp))
                            .clickable { passphrase = ""; showCryptoDialog = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VectorIcon(VectorGlyphs.Lock, OhosTheme.colors.text2, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("加密", color = OhosTheme.colors.text2, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(OhosTheme.colors.well, RoundedCornerShape(8.dp))
                            .clickable { highlightMode = !highlightMode }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(if (highlightMode) "编辑" else "高亮", color = OhosTheme.colors.text2, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(OhosTheme.colors.accent, RoundedCornerShape(8.dp))
                            .clickable { save() }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VectorIcon(VectorGlyphs.Check, OhosTheme.colors.onAccent, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("保存", color = OhosTheme.colors.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(org.jetbrains.compose.resources.stringResource(fileharbor.shared.generated.resources.Res.string.archive_preview),
                        color = OhosTheme.colors.text2)
                }
            }
            // 状态栏
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OhosTheme.colors.well)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (loading) "读取中…" else status,
                    color = OhosTheme.colors.text2,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // 编辑区：高亮查看 / 原文编辑
            val rules = SimpleSyntaxHighlighter.rulesFor(filePath)
            if (previewName.endsWith(".java", ignoreCase = true)) {
                JavaSourceView(content, Modifier.weight(1f).fillMaxWidth())
            } else if (previewName.isNotEmpty() || (highlightMode && rules != null)) {
                val lines = content.split('\n')
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(12.dp),
                ) {
                    items(lines) { line ->
                        if (rules == null) Text(line, color = OhosTheme.colors.text, fontSize = 14.sp)
                        else Text(
                            text = highlightLine(line, rules, OhosTheme.colors.text),
                            color = OhosTheme.colors.text,
                            fontSize = 14.sp,
                        )
                    }
                }
            } else {
                TextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(12.dp),
                    textStyle = TextStyle(
                        color = OhosTheme.colors.text,
                        fontSize = 14.sp,
                    ),
                )
            }
        }
        if (showCryptoDialog) {
            CryptoDialog()
        }
    }

    @Composable
    private fun CryptoDialog() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66000000))
                .clickable { showCryptoDialog = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .background(OhosTheme.colors.card, RoundedCornerShape(14.dp))
                    .padding(20.dp)
                    .clickable(enabled = false) {},
            ) {
                Text("笔记加密 / 解密", color = OhosTheme.colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("AES-256-GCM，密钥由口令 SHA-256 派生，随机 12 字节 IV", color = OhosTheme.colors.text2, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = OhosTheme.colors.text, fontSize = 14.sp),
                )
                Spacer(Modifier.height(12.dp))
                Row {
                    CryptoButton("加密笔记", OhosTheme.colors.accent, OhosTheme.colors.onAccent) { encryptNote() }
                    Spacer(Modifier.width(8.dp))
                    CryptoButton("解密笔记", OhosTheme.colors.well, OhosTheme.colors.text) { decryptNote() }
                }
                Spacer(Modifier.height(8.dp))
                CryptoButton("取消", OhosTheme.colors.well, OhosTheme.colors.text2) { showCryptoDialog = false }
            }
        }
    }

    @Composable
    private fun CryptoButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
        Box(
            modifier = Modifier
                .background(bg, RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(label, color = fg, fontSize = 13.sp)
        }
    }
}
