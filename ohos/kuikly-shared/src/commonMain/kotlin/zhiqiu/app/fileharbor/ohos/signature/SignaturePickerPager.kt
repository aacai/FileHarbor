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

/** 鸿蒙端签名选择页：签名应用时从已导入签名中选中一个用于签名。 */
@Page("fileharbor_signature_picker", supportInLocal = true)
internal class SignaturePickerPager : SignaturePagerBase() {

    private var revision by observable(0)
    private var message by observable("")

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
                    ctx.dslVectorIcon(VectorGlyphs.Lock, Color(0xFF1664FFL), 21f)
                    Text {
                        attr { marginLeft(8f); text("选择用于签名的密钥"); color(0xFF1F2329); fontSize(21f) }
                    }
                }
                Text {
                    attr { marginTop(6f); text(ctx.message.ifBlank { "共 ${SignatureBridge.list().size} 条已导入签名 · rev=$rev" }); color(0xFF1664FF); fontSize(13f) }
                }
                View {
                    attr {
                        marginTop(14f)
                        padding(14f)
                        backgroundColor(0xFFFFFFFF)
                        borderRadius(12f)
                    }
                    event {
                        click {
                            SignatureBridge.select(null)
                            ctx.closePager()
                        }
                    }
                    Text {
                        attr {
                            text("调试（默认）${if (SignatureBridge.active() == null) "  ✓" else ""}")
                            color(0xFF1F2329)
                            fontSize(15f)
                        }
                    }
                }
                for (key in SignatureBridge.list()) {
                    View {
                        attr {
                            marginTop(10f)
                            padding(14f)
                            backgroundColor(if (SignatureBridge.active()?.id == key.id) 0xFFE8F3FF else 0xFFFFFFFF)
                            borderRadius(12f)
                        }
                        event {
                            click {
                                if (key.locked) {
                                    ctx.message = "「${key.name}」已锁定，请先在签名管理中解锁"
                                } else {
                                    SignatureBridge.select(key.id)
                                    ctx.closePager()
                                }
                            }
                        }
                        Text {
                            attr {
                                text(key.name + if (SignatureBridge.active()?.id == key.id) "  ✓" else "")
                                color(0xFF1F2329)
                                fontSize(15f)
                            }
                        }
                        Text {
                            attr {
                                marginTop(4f)
                                text(this@SignaturePickerPager.labelOf(key))
                                color(0xFF4E5969)
                                fontSize(12f)
                            }
                        }
                    }
                }
                View {
                    attr {
                        marginTop(18f)
                        backgroundColor(0xFFE5E6EB)
                        borderRadius(8f)
                        padding(10f)
                    }
                    event { click { ctx.closePager() } }
                    Text {
                        attr { text("取消"); color(0xFF1F2329); fontSize(14f) }
                    }
                }
            }
        }
    }

    private fun labelOf(key: SignatureKey): String =
        (if (key.type == SignatureKeyType.PK8_PEM) "PK8 + X.509" else key.type.name) +
            " · ${key.alias}" + if (key.locked) " · 已锁定" else ""
}
