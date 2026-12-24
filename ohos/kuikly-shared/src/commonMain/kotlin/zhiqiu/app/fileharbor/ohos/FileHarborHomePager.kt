package zhiqiu.app.fileharbor.ohos

import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuikly.core.base.ViewBuilder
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
                    backgroundColor(0xFFF5F6F8)
                    paddingTop(safeTop + horizontalPadding)
                    paddingBottom(safeBottom + horizontalPadding)
                    paddingLeft(horizontalPadding)
                    paddingRight(horizontalPadding)
                }
                View {
                    attr {
                        backgroundColor(0xFFFFFFFF)
                        borderRadius(14f)
                        padding(20f)
                    }
                    Text {
                        attr {
                            text("FileHarbor")
                            color(0xFF1F2329)
                            fontSize(26f)
                        }
                    }
                    Text {
                        attr {
                            marginTop(10f)
                            text("Kuikly 鸿蒙端已接入，纯 Kotlin 业务逻辑通过 srcDir 直接复用。")
                            color(0xFF4E5969)
                            fontSize(14f)
                        }
                    }
                    Text {
                        attr {
                            marginTop(16f)
                            text("crypto-core sha256Hex(\"FileHarbor\") = ${"FileHarbor".sha256Hex()}")
                            color(0xFF1664FF)
                            fontSize(12f)
                        }
                    }
                }
            }
        }
    }
}
