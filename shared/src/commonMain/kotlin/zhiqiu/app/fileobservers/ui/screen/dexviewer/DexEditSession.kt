package zhiqiu.app.fileobservers.ui.screen.dexviewer

object DexEditSession {
    var onDexModified: ((String) -> Unit)? = null

    fun notifyModified(dexPath: String) {
        onDexModified?.invoke(dexPath)
    }
}
