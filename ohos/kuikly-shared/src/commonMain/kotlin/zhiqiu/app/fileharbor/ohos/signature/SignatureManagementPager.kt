package zhiqiu.app.fileharbor.ohos.signature

import zhiqiu.app.fileharbor.ohos.OhosTheme
import zhiqiu.app.fileharbor.ohos.dslArgb
import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Color
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.views.Scroller
import com.tencent.kuikly.core.views.Input
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.dslVectorIcon
import zhiqiu.app.fileharbor.signature.SignatureKey
import zhiqiu.app.fileharbor.signature.SignatureKeyType

/** 鸿蒙端签名数据管理页：导入 JKS / PKCS#12、查看/编辑/删除、选择用于签名的密钥、识别 HAP 签名。 */
@Page("fileharbor_signature_manager", supportInLocal = true)
internal class SignatureManagementPager : SignaturePagerBase() {

    private var revision by observable(0)
    private var mode by observable("list")
    private var message by observable("")
    private var selectedId by observable("")
    private var formName by observable("")
    private var formAlias by observable("")
    private var formStorePwd by observable("")
    private var formKeyPwd by observable("")
    private var hapPath by observable("")
    private var hapDetails by observable("")

    private val onKeysChanged: () -> Unit = { revision++ }

    override fun pageWillDestroy() {
        SignatureBridge.removeListener(onKeysChanged)
        ctxResetForm()
        super.pageWillDestroy()
    }

    override fun created() {
        super.created()
        SignatureBridge.addListener(onKeysChanged)
        profileJob("listProfiles")
        revision++
    }

    override fun body(): ViewBuilder {
        val ctx = this
        return {
            val pad = if (ctx.pagerData.pageViewWidth < 600f) 16f else 24f
            val safeTop = ctx.pagerData.safeAreaInsets.top
            val safeBottom = ctx.pagerData.safeAreaInsets.bottom
            // 读取版本变量以订阅签名数据变更
            val rev = ctx.revision
            Scroller {
                attr {
                    flex(1f)
                    backgroundColor(OhosTheme.colors.bg.dslArgb)
                    paddingTop(safeTop + pad)
                    paddingBottom(safeBottom + pad)
                    paddingLeft(pad)
                    paddingRight(pad)
                }

                View {
                    attr {
                        flexDirectionRow()
                        alignItemsCenter()
                    }
                    ctx.dslVectorIcon(VectorGlyphs.Lock, Color(OhosTheme.colors.accent.dslArgb), 22f)
                    Text {
                        attr {
                            marginLeft(8f)
                            text("签名数据管理")
                            color(OhosTheme.colors.text.dslArgb)
                            fontSize(22f)
                        }
                    }
                }
                Text {
                    attr {
                        marginTop(6f)
                        text(ctx.message)
                        color(OhosTheme.colors.accent.dslArgb)
                        fontSize(13f)
                    }
                }

                when (ctx.mode) {
                    "import" -> ctx.buildImportForm(rev).invoke(this)
                    "detail" -> ctx.buildDetail(rev).invoke(this)
                    "edit" -> ctx.buildEditForm(rev).invoke(this)
                    else -> {
                        ctx.buildList(rev).invoke(this)
                        ctx.profilePanel().invoke(this)
                    }
                }

                View {
                    attr {
                        marginTop(20f)
                        backgroundColor(OhosTheme.colors.card.dslArgb)
                        borderRadius(14f)
                        padding(16f)
                    }
                    Text {
                        attr {
                            text("HAP 签名识别（输入 HAP 文件路径）")
                            color(OhosTheme.colors.text.dslArgb)
                            fontSize(15f)
                        }
                    }
                    ctx.inputField("HAP / HSP", ctx.hapPath) { ctx.hapPath = it }.invoke(this)
                    View {
                        attr {
                            marginTop(10f)
                            backgroundColor(OhosTheme.colors.accent.dslArgb)
                            borderRadius(8f)
                            padding(10f)
                        }
                        event {
                            click {
                                val details = SignatureBridge.inspectHap(ctx.hapPath)
                                ctx.hapDetails = if (details == null) {
                                    "未识别到有效 HAP 签名或文件不可读"
                                } else {
                                    buildString {
                                        append("签名方案：").append(details.schemeLabel).append('\n')
                                        append("证书数量：").append(details.certificates.size).append('\n')
                                        details.certificates.forEachIndexed { i, cert ->
                                            append("证书 ${i + 1}：").append(cert.subjectDn).append('\n')
                                            append("SHA-256：").append(cert.sha256Fingerprint).append('\n')
                                        }
                                        details.bundleName?.let { append("包名：").append(it) }
                                    }
                                }
                                ctx.message = "HAP 签名识别完成"
                            }
                        }
                        Text {
                            attr {
                                text("识别 HAP 签名")
                                color(OhosTheme.colors.onAccent.dslArgb)
                                fontSize(14f)
                            }
                        }
                    }
                    Text {
                        attr {
                            marginTop(10f)
                            text(ctx.hapDetails)
                            color(OhosTheme.colors.text2.dslArgb)
                            fontSize(12f)
                        }
                    }
                }

                View {
                    attr {
                        marginTop(20f)
                        backgroundColor(OhosTheme.colors.accent.dslArgb)
                        borderRadius(8f)
                        padding(10f)
                    }
                    event { click { ctx.closePager() } }
                    Text {
                        attr {
                            text("返回")
                            color(OhosTheme.colors.onAccent.dslArgb)
                            fontSize(14f)
                        }
                    }
                }
            }
        }
    }

    private data class Profile(val id: String, val app: String, val kind: String, val fingerprint: String)
    private var profiles by observable(emptyList<Profile>())
    private var index by observable(0)
    private var deleting by observable("")
    private var status by observable("")
    private var busy = false

    private fun profileJob(operation: String, id: String = "") {
        if (busy) return
        busy = true
        deleting = ""
        status = "处理中…"
        acquireModule<SignatureNativeModule>(SignatureNativeModule.MODULE_NAME)
            .packageJob(operation, "", member = id) { raw ->
                busy = false
                val rows = raw?.optJSONArray("items")
                if (raw?.optBoolean("ok") != true || rows == null) {
                    status = raw?.optString("message").orEmpty().ifBlank { "授权操作失败" }
                } else {
                    val updated = (0 until rows.length()).mapNotNull { i ->
                        rows.optJSONObject(i)?.let {
                            Profile(it.optString("id"), it.optString("app"), it.optString("kind"), it.optString("fingerprint"))
                        }
                    }
                    val focus = if (operation == "importProfile" && id.isEmpty()) {
                        updated.indexOfFirst { it !in profiles }
                    } else updated.indexOfFirst { it.id == id }
                    index = if (focus >= 0) focus else index.coerceAtMost((updated.size - 1).coerceAtLeast(0))
                    profiles = updated
                    status = when (operation) {
                        "deleteProfile" -> "已删除授权副本，原文件保留"
                        "importProfile" -> "已保存授权"
                        else -> ""
                    }
                }
            }
    }

    private fun stepProfile(delta: Int) {
        if (busy || profiles.isEmpty()) return
        deleting = ""
        status = ""
        index = (index + delta + profiles.size) % profiles.size
    }

    private fun profilePanel(): ViewBuilder = {
        val ctx = this@SignatureManagementPager
        View {
            attr {
                marginTop(14f)
                backgroundColor(OhosTheme.colors.card.dslArgb)
                borderRadius(14f)
                padding(16f)
            }
            Text { attr {
                text("一键签名授权（${ctx.profiles.size}）")
                color(OhosTheme.colors.text.dslArgb)
                fontSize(16f)
            } }
            Text { attr {
                marginTop(8f)
                val current = ctx.profiles.getOrNull(ctx.index)
                text(if (current == null) "暂无授权，可导入 .p7b 文件" else buildString {
                    append("${ctx.index + 1} / ${ctx.profiles.size}  ·  ${current.kind}\n")
                    append(current.app)
                    if (current.fingerprint.isNotEmpty()) {
                        append("\n证书 SHA-256\n")
                        append(current.fingerprint.chunked(8).joinToString(" "))
                    } else append("\n" + current.id.take(15))
                })
                color(OhosTheme.colors.text.dslArgb)
                fontSize(13f)
            } }
            Text { attr {
                marginTop(6f)
                text(if (ctx.deleting.isNotEmpty()) "再次点删除以移除当前授权副本，原文件保留" else ctx.status)
                color(OhosTheme.colors.accent.dslArgb)
                fontSize(13f)
            } }
            View {
                attr { marginTop(10f); flexDirectionRow() }
                ctx.actionButton("上一条") { ctx.stepProfile(-1) }.invoke(this)
                ctx.actionButton("下一条") { ctx.stepProfile(1) }.invoke(this)
            }
            View {
                attr { marginTop(10f); flexDirectionRow() }
                ctx.actionButton("导入") { ctx.profileJob("importProfile") }.invoke(this)
                ctx.actionButton("更换") {
                    ctx.profiles.getOrNull(ctx.index)?.let { ctx.profileJob("importProfile", it.id) }
                }.invoke(this)
                ctx.actionButton("删除") {
                    ctx.profiles.getOrNull(ctx.index)?.let {
                        if (ctx.deleting == it.id) ctx.profileJob("deleteProfile", it.id)
                        else ctx.deleting = it.id
                    }
                }.invoke(this)
            }
        }
    }

    private fun buildList(rev: Int): ViewBuilder = {
        val ctx = this@SignatureManagementPager
        View {
            attr {
                marginTop(14f)
                backgroundColor(OhosTheme.colors.card.dslArgb)
                borderRadius(14f)
                padding(16f)
            }
            Text {
                attr {
                    text("已导入签名（${SignatureBridge.list().size}）")
                    color(OhosTheme.colors.text.dslArgb)
                    fontSize(16f)
                }
            }
            Text {
                attr {
                    marginTop(6f)
                    text("当前使用：${SignatureBridge.active()?.name ?: "未选择"}")
                    color(OhosTheme.colors.text2.dslArgb)
                    fontSize(12f)
                }
            }
            View {
                attr {
                    marginTop(10f)
                    backgroundColor(OhosTheme.colors.accent.dslArgb)
                    borderRadius(8f)
                    padding(10f)
                }
                event {
                    click {
                        this@SignatureManagementPager.ctxResetForm()
                        ctx.mode= "import"
                    }
                }
                Text {
                    attr { text("导入 JKS / PKCS#12"); color(OhosTheme.colors.onAccent.dslArgb); fontSize(14f) }
                }
            }
            for (key in SignatureBridge.list()) {
                View {
                    attr {
                        marginTop(12f)
                        padding(12f)
                        backgroundColor(OhosTheme.colors.wellHi.dslArgb)
                        borderRadius(10f)
                    }
                    Text {
                        attr {
                            text(key.name)
                            color(OhosTheme.colors.text.dslArgb)
                            fontSize(15f)
                        }
                    }
                    Text {
                        attr {
                            marginTop(4f)
                            text(ctx.labelOf(key))
                            color(OhosTheme.colors.text2.dslArgb)
                            fontSize(12f)
                        }
                    }
                    View {
                        attr { marginTop(8f) }
                        ctx.actionButton("选择") {
                            if (key.locked) {
                                ctx.ctxResetForm()
                                ctx.selectedId= key.id
                                ctx.formAlias = key.alias
                                ctx.formName = key.name
                                ctx.mode= "edit"
                                ctx.message= "请重新输入密码以解锁"
                            } else {
                                SignatureBridge.select(key.id)
                                ctx.message= "已选择：${key.name}"
                            }
                        }.invoke(this)
                        ctx.actionButton("详情") {
                            ctx.selectedId= key.id
                            ctx.mode= "detail"
                        }.invoke(this)
                        ctx.actionButton("编辑") {
                            ctx.selectedId= key.id
                            ctx.formName= key.name
                            ctx.formAlias= key.alias
                            ctx.formStorePwd= ""
                            ctx.formKeyPwd= ""
                            ctx.mode= "edit"
                        }.invoke(this)
                        ctx.actionButton("删除") {
                            SignatureBridge.remove(key.id)
                            ctx.message= "已删除：${key.name}"
                        }.invoke(this)
                    }
                }
            }
            View {
                attr {
                    marginTop(12f)
                    backgroundColor(OhosTheme.colors.well.dslArgb)
                    borderRadius(8f)
                    padding(10f)
                }
                event {
                    click {
                        SignatureBridge.select(null)
                        ctx.message= "已取消选择密钥"
                    }
                }
                Text {
                    attr { text("取消选择密钥"); color(OhosTheme.colors.text.dslArgb); fontSize(14f) }
                }
            }
        }
    }

    private fun buildImportForm(rev: Int): ViewBuilder = {
        val ctx = this@SignatureManagementPager
        View {
            attr {
                marginTop(14f)
                backgroundColor(OhosTheme.colors.card.dslArgb)
                borderRadius(14f)
                padding(16f)
            }
            Text {
                attr { text("导入 JKS / PKCS#12"); color(OhosTheme.colors.text.dslArgb); fontSize(16f) }
            }
            ctx.inputField("名称", ctx.formName) { ctx.formName = it }.invoke(this)
            ctx.inputField("别名", ctx.formAlias) { ctx.formAlias = it }.invoke(this)
            ctx.inputField("密钥库密码", ctx.formStorePwd, true) { ctx.formStorePwd = it }.invoke(this)
            ctx.inputField("密钥密码（默认同库密码）", ctx.formKeyPwd, true) { ctx.formKeyPwd = it }.invoke(this)
            View {
                attr { marginTop(10f); backgroundColor(OhosTheme.colors.accent.dslArgb); borderRadius(8f); padding(10f) }
                event {
                    click {
                        if (ctx.formAlias.isBlank() || ctx.formStorePwd.isBlank()) {
                            ctx.message= "请填写别名与密钥库密码"
                        } else {
                            SignatureBridge.pickAndImportJks(
                                name = ctx.formName,
                                alias = ctx.formAlias,
                                storePassword = ctx.formStorePwd,
                                keyPassword = ctx.formKeyPwd.ifBlank { ctx.formStorePwd },
                            ) { ok, msg ->
                                ctx.message= msg
                                if (ok) { ctx.formStorePwd = ""; ctx.formKeyPwd = ""; ctx.mode = "list" }
                            }
                        }
                    }
                }
                Text {
                    attr { text("选择密钥库并导入"); color(OhosTheme.colors.onAccent.dslArgb); fontSize(14f) }
                }
            }
            View {
                attr { marginTop(10f); backgroundColor(OhosTheme.colors.well.dslArgb); borderRadius(8f); padding(10f) }
                event { click { ctx.ctxResetForm(); ctx.mode= "list" } }
                Text {
                    attr { text("取消"); color(OhosTheme.colors.text.dslArgb); fontSize(14f) }
                }
            }
        }
    }

    private fun buildDetail(rev: Int): ViewBuilder = {
        val ctx = this@SignatureManagementPager
        val key = SignatureBridge.find(ctx.selectedId)
        View {
            attr {
                marginTop(14f)
                backgroundColor(OhosTheme.colors.card.dslArgb)
                borderRadius(14f)
                padding(16f)
            }
            Text {
                attr { text("签名详情"); color(OhosTheme.colors.text.dslArgb); fontSize(16f) }
            }
            if (key != null) {
                Text {
                    attr { marginTop(8f); text("名称：${key.name}"); color(OhosTheme.colors.text2.dslArgb); fontSize(13f) }
                }
                Text {
                    attr { marginTop(6f); text("类型：${ctx.labelOf(key)}"); color(OhosTheme.colors.text2.dslArgb); fontSize(13f) }
                }
                Text {
                    attr { marginTop(6f); text("别名：${key.alias}"); color(OhosTheme.colors.text2.dslArgb); fontSize(13f) }
                }
                Text {
                    attr { marginTop(6f); text("密钥文件：${key.filePath}"); color(OhosTheme.colors.text2.dslArgb); fontSize(12f) }
                }
                key.certificatePath?.let {
                    Text {
                        attr { marginTop(6f); text("证书文件：$it"); color(OhosTheme.colors.text2.dslArgb); fontSize(12f) }
                    }
                }
                Text {
                    attr {
                        marginTop(6f)
                        text("状态：${if (key.locked) "已锁定" else "已解锁"}${if (SignatureBridge.active()?.id == key.id) " · 已选中" else ""}")
                        color(OhosTheme.colors.text2.dslArgb)
                        fontSize(13f)
                    }
                }
            } else {
                Text {
                    attr { marginTop(8f); text("签名数据不存在"); color(OhosTheme.colors.dangerText.dslArgb); fontSize(13f) }
                }
            }
            View {
                attr { marginTop(12f); backgroundColor(OhosTheme.colors.well.dslArgb); borderRadius(8f); padding(10f) }
                event { click { ctx.ctxResetForm(); ctx.mode= "list" } }
                Text {
                    attr { text("返回列表"); color(OhosTheme.colors.text.dslArgb); fontSize(14f) }
                }
            }
        }
    }

    private fun buildEditForm(rev: Int): ViewBuilder = {
        val ctx = this@SignatureManagementPager
        val key = SignatureBridge.find(ctx.selectedId)
        View {
            attr {
                marginTop(14f)
                backgroundColor(OhosTheme.colors.card.dslArgb)
                borderRadius(14f)
                padding(16f)
            }
            Text {
                attr { text(if (key?.locked == true) "解锁签名数据" else "编辑签名数据"); color(OhosTheme.colors.text.dslArgb); fontSize(16f) }
            }
            if (key?.locked == true) {
                Text { attr { text(key.alias); color(OhosTheme.colors.text.dslArgb) } }
            } else {
                ctx.inputField("名称", ctx.formName) { ctx.formName = it }.invoke(this)
                ctx.inputField("别名", ctx.formAlias) { ctx.formAlias = it }.invoke(this)
            }
            ctx.inputField("密钥库密码", ctx.formStorePwd, true) { ctx.formStorePwd = it }.invoke(this)
            ctx.inputField("密钥密码（默认同库密码）", ctx.formKeyPwd, true) { ctx.formKeyPwd = it }.invoke(this)
            View {
                attr { marginTop(10f); backgroundColor(OhosTheme.colors.accent.dslArgb); borderRadius(8f); padding(10f) }
                event {
                    click {
                        if (key == null) {
                            ctx.message= "签名数据不存在"
                        } else if (key.locked) {
                            SignatureBridge.unlock(key.id, ctx.formStorePwd, ctx.formKeyPwd) { ok, msg ->
                                ctx.message= msg
                                if (ok) { ctx.formStorePwd = ""; ctx.formKeyPwd = ""; ctx.mode = "list" }
                            }
                        } else {
                            SignatureBridge.update(key.id) {
                                it.copy(
                                    name = ctx.formName.ifBlank { it.name },
                                    alias = ctx.formAlias.ifBlank { it.alias },
                                    storePassword = ctx.formStorePwd.ifBlank { it.storePassword },
                                    keyPassword = ctx.formKeyPwd.ifBlank { it.keyPassword },
                                )
                            }
                            ctx.ctxResetForm()
                            ctx.message= "已保存修改"
                            ctx.mode= "list"
                        }
                    }
                }
                Text {
                    attr { text(if (key?.locked == true) "解锁" else "保存"); color(OhosTheme.colors.onAccent.dslArgb); fontSize(14f) }
                }
            }
            View {
                attr { marginTop(10f); backgroundColor(OhosTheme.colors.well.dslArgb); borderRadius(8f); padding(10f) }
                event { click { ctx.ctxResetForm(); ctx.mode= "list" } }
                Text {
                    attr { text("取消"); color(OhosTheme.colors.text.dslArgb); fontSize(14f) }
                }
            }
        }
    }

    private fun inputField(label: String, initial: String, secret: Boolean = false, update: (String) -> Unit): ViewBuilder = {
        Input {
            attr {
                height(44f)
                marginTop(8f)
                backgroundColor(OhosTheme.colors.well.dslArgb)
                color(Color(OhosTheme.colors.text.dslArgb))
                placeholderColor(Color(OhosTheme.colors.text2.dslArgb))
                placeholder(label)
                if (secret) keyboardTypePassword()
                text(initial)
            }
            event { textDidChange { update(it.text) } }
        }
    }

    private fun actionButton(title: String, onClick: () -> Unit): ViewBuilder = {
        View {
            attr {
                marginRight(8f)
                backgroundColor(OhosTheme.colors.accentSoft.dslArgb)
                borderRadius(6f)
                padding(8f)
            }
            event { click { onClick() } }
            Text {
                attr { text(title); color(OhosTheme.colors.accent.dslArgb); fontSize(12f) }
            }
        }
    }

    private fun labelOf(key: SignatureKey): String =
        (if (key.type == SignatureKeyType.PK8_PEM) "PK8 + X.509" else key.type.name) +
            " · ${key.alias}" + if (key.locked) " · 已锁定" else ""

    private fun ctxResetForm() {
        formName = ""
        formAlias = ""
        formStorePwd = ""
        formKeyPwd = ""
        message = ""
    }
}

