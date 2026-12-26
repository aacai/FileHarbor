package zhiqiu.app.fileharbor.ohos.signature

import com.tencent.kuikly.core.module.Module
import com.tencent.kuikly.core.module.RouterModule
import com.tencent.kuikly.core.module.SharedPreferencesModule
import com.tencent.kuikly.core.pager.Pager

/** 签名相关 Kuikly 页面公共基类：注册原生 Module 并初始化签名数据桥接。 */
abstract class SignaturePagerBase : Pager() {

    override fun createExternalModules(): Map<String, Module>? = mapOf(
        SignatureNativeModule.MODULE_NAME to SignatureNativeModule(),
    )

    override fun created() {
        super.created()
        SignatureBridge.attach(
            prefs = acquireModule<SharedPreferencesModule>(SharedPreferencesModule.MODULE_NAME),
            native = acquireModule<SignatureNativeModule>(SignatureNativeModule.MODULE_NAME),
        )
    }

    protected fun closePager() {
        acquireModule<RouterModule>(RouterModule.MODULE_NAME).closePage()
    }
}
