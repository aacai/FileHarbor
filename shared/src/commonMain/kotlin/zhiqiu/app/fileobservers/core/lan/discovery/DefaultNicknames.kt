package zhiqiu.app.fileobservers.core.lan.discovery

/**
 * 默认搞怪网名池。
 *
 * 当发现的设备没有 alias（或本 App 用户未配置别名）时，
 * 从池中随机取一个并稳定复用（基于 fingerprint 映射），
 * 使设备列表更生动、双向可见时在本机 LocalSend 列表也直观。
 */
object DefaultNicknames {
    val ALL: List<String> = listOf(
        "摸鱼的小猫",
        "不想上班的咸鱼",
        "暗中观察的仓鼠",
        "暴躁的奶茶",
        "一只睡不醒的猪",
        "佛系打工人",
        "偷偷干饭的狗",
        "网瘾中年大叔",
        "困到模糊的土豆",
        "在逃公主"
    )

    /**
     * 基于 fingerprint 稳定映射一个网名（同一指纹始终同一名字）。
     */
    fun stableNickname(fingerprint: String): String {
        if (fingerprint.isEmpty()) return ALL.first()
        val hash = fingerprint.lowercase().fold(0) { acc, c -> (acc * 31 + c.code) and 0x7fffffff }
        return ALL[hash % ALL.size]
    }

    /**
     * 随机取一个网名（用于本机首次生成别名）。
     */
    fun random(): String = ALL.random()
}
