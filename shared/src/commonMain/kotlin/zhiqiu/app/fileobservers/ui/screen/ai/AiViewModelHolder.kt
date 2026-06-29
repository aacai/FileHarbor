package zhiqiu.app.fileobservers.ui.screen.ai

object AiViewModelHolder {
    private var instance: AiViewModel? = null

    fun getViewModel(): AiViewModel {
        return instance ?: AiViewModel().also { instance = it }
    }

    fun clear() {
        instance = null
    }
}
