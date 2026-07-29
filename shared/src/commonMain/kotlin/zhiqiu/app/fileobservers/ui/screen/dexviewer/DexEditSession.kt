package zhiqiu.app.fileobservers.ui.screen.dexviewer

object DexEditSession {
    var onDexModified: ((String) -> Unit)? = null

    /**
     * 已修改但尚未被 DexViewer 消费的 dex 路径。
     * 编辑器保存时 DexViewer 可能已被导航移出组合（onDexModified 为 null），
     * 通知会丢失；此集合保证修改记录不依赖回调注册时机。
     */
    private val pendingModified = mutableSetOf<String>()

    fun notifyModified(dexPath: String) {
        val callback = onDexModified
        if (callback != null) {
            // 回调在线，直接投递，不留 pending，避免残留记录导致已保存的 dex 被再次误标脏
            callback(dexPath)
        } else {
            pendingModified.add(dexPath)
        }
    }

    /** 取出并清空待消费的修改记录（DexViewer 重新进入组合时调用）。 */
    fun consumePending(): Set<String> {
        if (pendingModified.isEmpty()) return emptySet()
        val result = pendingModified.toSet()
        pendingModified.clear()
        return result
    }
}
