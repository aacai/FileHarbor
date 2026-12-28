package zhiqiu.app.fileharbor.ohos.signature

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.Color
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.reactive.handler.observable
import com.tencent.kuikly.core.views.Scroller
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import zhiqiu.app.fileharbor.ohos.icons.VectorGlyphs
import zhiqiu.app.fileharbor.ohos.icons.dslVectorIcon
import zhiqiu.app.fileharbor.signature.SignatureKey
import zhiqiu.app.fileharbor.signature.SignatureKeyType

/** 鸿蒙端签名数据管理页：导入 key.jks、查看/编辑/删除、选择用于签名的密钥、识别 HAP 签名。 */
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

    override fun created() {
        super.created()
        SignatureBridge.addListener { revision++ }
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
                    backgroundColor(0xFFF5F6F8)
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
                    ctx.dslVectorIcon(VectorGlyphs.Lock, Color(0xFF1664FFL), 22f)
                    Text {
                        attr {
                            marginLeft(8f)
                            text("签名数据管理")
                            color(0xFF1F2329)
                            fontSize(22f)
                        }
                    }
                }
                Text {
                    attr {
                        marginTop(6f)
                        text(ctx.message)
                        color(0xFF1664FF)
                        fontSize(13f)
                    }
                }

                when (ctx.mode) {
                    "import" -> ctx.buildImportForm(rev).invoke(this)
                    "detail" -> ctx.buildDetail(rev).invoke(this)
                    "edit" -> ctx.buildEditForm(rev).invoke(this)
                    else -> ctx.buildList(rev).invoke(this)
                }

                View {
                    attr {
                        marginTop(20f)
                        backgroundColor(0xFFFFFFFF)
                        borderRadius(14f)
                        padding(16f)
                    }
                    Text {
                        attr {
                            text("HAP 签名识别（输入 HAP 文件路径）")
                            color(0xFF1F2329)
                            fontSize(15f)
                        }
                    }
                    Text {
                        attr {
                            marginTop(8f)
                            text(ctx.hapPath)
                            color(0xFF4E5969)
                            fontSize(13f)
                        }
                        event {
                            click {
                                ctx.message = "请在原生侧输入或选择 HAP 文件路径"
                            }
                        }
                    }
                    View {
                        attr {
                            marginTop(10f)
                            backgroundColor(0xFF1664FF)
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
                                color(0xFFFFFFFF)
                                fontSize(14f)
                            }
                        }
                    }
                    Text {
                        attr {
                            marginTop(10f)
                            text(ctx.hapDetails)
                            color(0xFF4E5969)
                            fontSize(12f)
                        }
                    }
                }

                View {
                    attr {
                        marginTop(20f)
                        backgroundColor(0xFF1664FF)
                        borderRadius(8f)
                        padding(10f)
                    }
                    event { click { ctx.closePager() } }
                    Text {
                        attr {
                            text("返回")
                            color(0xFFFFFFFF)
                            fontSize(14f)
                        }
                    }
                }
            }
        }
    }

    private fun buildList(rev: Int): ViewBuilder = {
        val ctx = this@SignatureManagementPager
        View {
            attr {
                marginTop(14f)
                backgroundColor(0xFFFFFFFF)
                borderRadius(14f)
                padding(16f)
            }
            Text {
                attr {
                    text("已导入签名（${SignatureBridge.list().size}）")
                    color(0xFF1F2329)
                    fontSize(16f)
                }
            }
            Text {
                attr {
                    marginTop(6f)
                    text("当前使用：${SignatureBridge.active()?.name ?: "调试（默认）"} · rev=$rev")
                    color(0xFF4E5969)
                    fontSize(12f)
                }
            }
            View {
                attr {
                    marginTop(10f)
                    backgroundColor(0xFF1664FF)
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
                    attr { text("导入 key.jks"); color(0xFFFFFFFF); fontSize(14f) }
                }
            }
            for (key in SignatureBridge.list()) {
                View {
                    attr {
                        marginTop(12f)
                        padding(12f)
                        backgroundColor(0xFFF7F8FA)
                        borderRadius(10f)
                    }
                    Text {
                        attr {
                            text(key.name)
                            color(0xFF1F2329)
                            fontSize(15f)
                        }
                    }
                    Text {
                        attr {
                            marginTop(4f)
                            text(ctx.labelOf(key))
                            color(0xFF4E5969)
                            fontSize(12f)
                        }
                    }
                    View {
                        attr { marginTop(8f) }
                        ctx.actionButton("选择") {
                            if (key.locked) {
                                ctx.selectedId= key.id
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
                    backgroundColor(0xFFE5E6EB)
                    borderRadius(8f)
                    padding(10f)
                }
                event {
                    click {
                        SignatureBridge.select(null)
                        ctx.message= "已切换为调试（默认）签名"
                    }
                }
                Text {
                    attr { text("使用调试（默认）签名"); color(0xFF1F2329); fontSize(14f) }
                }
            }
        }
    }

    private fun buildImportForm(rev: Int): ViewBuilder = {
        val ctx = this@SignatureManagementPager
        View {
            attr {
                marginTop(14f)
                backgroundColor(0xFFFFFFFF)
                borderRadius(14f)
                padding(16f)
            }
            Text {
                attr { text("导入 key.jks"); color(0xFF1F2329); fontSize(16f) }
            }
            Text {
                attr { marginTop(8f); text("名称：$ctx.formName"); color(0xFF4E5969); fontSize(13f) }
            }
            Text {
                attr { marginTop(6f); text("别名：$ctx.formAlias"); color(0xFF4E5969); fontSize(13f) }
            }
            Text {
                attr { marginTop(6f); text("库密码：${if (ctx.formStorePwd.isEmpty()) "未填写" else "已填写"}"); color(0xFF4E5969); fontSize(13f) }
            }
            Text {
                attr { marginTop(6f); text("密钥密码：${if (ctx.formKeyPwd.isEmpty()) "未填写" else "已填写"}"); color(0xFF4E5969); fontSize(13f) }
            }
            Text {
                attr { marginTop(6f); text("提示：点击导入后请在系统文件选择器中选中 key.jks"); color(0xFF86909C); fontSize(12f) }
            }
            View {
                attr { marginTop(10f); backgroundColor(0xFF1664FF); borderRadius(8f); padding(10f) }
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
                                if (ok) ctx.mode= "list"
                            }
                        }
                    }
                }
                Text {
                    attr { text("选择 key.jks 并导入"); color(0xFFFFFFFF); fontSize(14f) }
                }
            }
            View {
                attr { marginTop(10f); backgroundColor(0xFFE5E6EB); borderRadius(8f); padding(10f) }
                event { click { ctx.mode= "list" } }
                Text {
                    attr { text("取消"); color(0xFF1F2329); fontSize(14f) }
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
                backgroundColor(0xFFFFFFFF)
                borderRadius(14f)
                padding(16f)
            }
            Text {
                attr { text("签名详情"); color(0xFF1F2329); fontSize(16f) }
            }
            if (key != null) {
                Text {
                    attr { marginTop(8f); text("名称：${key.name}"); color(0xFF4E5969); fontSize(13f) }
                }
                Text {
                    attr { marginTop(6f); text("类型：${ctx.labelOf(key)}"); color(0xFF4E5969); fontSize(13f) }
                }
                Text {
                    attr { marginTop(6f); text("别名：${key.alias}"); color(0xFF4E5969); fontSize(13f) }
                }
                Text {
                    attr { marginTop(6f); text("密钥文件：${key.filePath}"); color(0xFF4E5969); fontSize(12f) }
                }
                key.certificatePath?.let {
                    Text {
                        attr { marginTop(6f); text("证书文件：$it"); color(0xFF4E5969); fontSize(12f) }
                    }
                }
                Text {
                    attr {
                        marginTop(6f)
                        text("状态：${if (key.locked) "已锁定" else "已解锁"}${if (SignatureBridge.active()?.id == key.id) " · 已选中" else ""}")
                        color(0xFF4E5969)
                        fontSize(13f)
                    }
                }
            } else {
                Text {
                    attr { marginTop(8f); text("签名数据不存在"); color(0xFFF44336); fontSize(13f) }
                }
            }
            View {
                attr { marginTop(12f); backgroundColor(0xFFE5E6EB); borderRadius(8f); padding(10f) }
                event { click { ctx.mode= "list" } }
                Text {
                    attr { text("返回列表"); color(0xFF1F2329); fontSize(14f) }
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
                backgroundColor(0xFFFFFFFF)
                borderRadius(14f)
                padding(16f)
            }
            Text {
                attr { text(if (key?.locked == true) "解锁签名数据" else "编辑签名数据"); color(0xFF1F2329); fontSize(16f) }
            }
            Text {
                attr { marginTop(8f); text("名称：$ctx.formName"); color(0xFF4E5969); fontSize(13f) }
            }
            Text {
                attr { marginTop(6f); text("别名：$ctx.formAlias"); color(0xFF4E5969); fontSize(13f) }
            }
            Text {
                attr { marginTop(6f); text("库密码：${if (ctx.formStorePwd.isEmpty()) "留空不修改" else "已填写"}"); color(0xFF4E5969); fontSize(13f) }
            }
            Text {
                attr { marginTop(6f); text("密钥密码：${if (ctx.formKeyPwd.isEmpty()) "留空不修改" else "已填写"}"); color(0xFF4E5969); fontSize(13f) }
            }
            View {
                attr { marginTop(10f); backgroundColor(0xFF1664FF); borderRadius(8f); padding(10f) }
                event {
                    click {
                        if (key == null) {
                            ctx.message= "签名数据不存在"
                        } else if (key.locked) {
                            SignatureBridge.unlock(key.id, ctx.formStorePwd, ctx.formKeyPwd) { ok, msg ->
                                ctx.message= msg
                                if (ok) ctx.mode= "list"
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
                            ctx.message= "已保存修改"
                            ctx.mode= "list"
                        }
                    }
                }
                Text {
                    attr { text(if (key?.locked == true) "解锁" else "保存"); color(0xFFFFFFFF); fontSize(14f) }
                }
            }
            View {
                attr { marginTop(10f); backgroundColor(0xFFE5E6EB); borderRadius(8f); padding(10f) }
                event { click { ctx.mode= "list" } }
                Text {
                    attr { text("取消"); color(0xFF1F2329); fontSize(14f) }
                }
            }
        }
    }

    private fun actionButton(title: String, onClick: () -> Unit): ViewBuilder = {
        View {
            attr {
                marginRight(8f)
                backgroundColor(0xFFE8F3FF)
                borderRadius(6f)
                padding(8f)
            }
            event { click { onClick() } }
            Text {
                attr { text(title); color(0xFF1664FF); fontSize(12f) }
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

