package zhiqiu.app.fileobservers.ui.screen.lan

import zhiqiu.app.fileobservers.data.SettingsRepository

/**
 * ViewModel 持有者（单例管理）
 */
object LanViewModelHolder {
    private var viewModel: LanViewModel? = null

    fun getViewModel(): LanViewModel {
        return viewModel ?: LanViewModel(
            settingsRepository = SettingsRepository()
        ).also { viewModel = it }
    }

    fun clearViewModel() {
        viewModel = null
    }

    /** 返回已存在的实例（不触发创建），供其它页面在实例已存在时通知清空 */
    fun current(): LanViewModel? = viewModel
}
