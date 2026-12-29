package zhiqiu.app.fileharbor.ohos

import zhiqiu.app.fileharbor.ohos.OhosTheme
import zhiqiu.app.fileharbor.ohos.dslArgb
import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.ViewBuilder
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.pager.Pager
import com.tencent.kuikly.core.views.Scroller
import com.tencent.kuikly.core.views.Text
import com.tencent.kuikly.core.views.View
import zhiqiu.crypto.sha256Hex

@Page("fileharbor_home", supportInLocal = true)
class FileHarborHomePager : Pager() {
    override fun body(): ViewBuilder {
        val ctx = this
        return {
            val horizontalPadding = if (ctx.pagerData.pageViewWidth < 600f) 16f else 24f
            val safeTop = ctx.pagerData.safeAreaInsets.top
            val safeBottom = ctx.pagerData.safeAreaInsets.bottom
            Scroller {
                attr {
                    flex(1f)
                    backgroundColor(OhosTheme.colors.bg.dslArgb)
                    paddingTop(safeTop + horizontalPadding)
                    paddingBottom(safeBottom + horizontalPadding)
                    paddingLeft(horizontalPadding)
                    paddingRight(horizontalPadding)
                }
                View {
                    attr {
                        backgroundColor(OhosTheme.colors.card.dslArgb)
                        borderRadius(14f)
                        padding(20f)
                    }
                    Text {
                        attr {
                            text("FileHarbor")
                            color(OhosTheme.colors.text.dslArgb)
                            fontSize(26f)
                        }
                    }
                    Text {
                        attr {
                            marginTop(10f)
                            text("Kuikly 鸿蒙端已接入，纯 Kotlin 业务逻辑通过 srcDir 直接复用。")
                            color(OhosTheme.colors.text2.dslArgb)
                            fontSize(14f)
                        }
                    }
                    Text {
                        attr {
                            marginTop(16f)
                            text("crypto-core sha256Hex(\"FileHarbor\") = ${"FileHarbor".sha256Hex()}")
                            color(OhosTheme.colors.accent.dslArgb)
                            fontSize(12f)
                        }
                    }
                    View {
                        attr {
                            marginTop(18f)
                            backgroundColor(OhosTheme.colors.accent.dslArgb)
                            borderRadius(8f)
                            padding(12f)
                        }
                        event {
                            click {
                                ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                                    .openPage("fileharbor_signature_manager")
                            }
                        }
                        Text {
                            attr {
                                text("签名数据管理")
                                color(OhosTheme.colors.onAccent.dslArgb)
                                fontSize(15f)
                            }
                        }
                    }
                    View {
                        attr {
                            marginTop(10f)
                            backgroundColor(OhosTheme.colors.accentSoft.dslArgb)
                            borderRadius(8f)
                            padding(12f)
                        }
                        event {
                            click {
                                ctx.acquireModule<RouterModule>(RouterModule.MODULE_NAME)
                                    .openPage("fileharbor_signature_picker")
                            }
                        }
                        Text {
                            attr {
                                text("选择用于签名的密钥")
                                color(OhosTheme.colors.accent.dslArgb)
                                fontSize(15f)
                            }
                        }
                    }
                }
            }
        }
    }
}
