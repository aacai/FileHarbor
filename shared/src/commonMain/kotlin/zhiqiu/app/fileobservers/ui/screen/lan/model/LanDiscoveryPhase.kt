package zhiqiu.app.fileobservers.ui.screen.lan.model

/** 局域网发现 UI 阶段（与日志/实际扫描任务严格同步） */
enum class LanDiscoveryPhase {
    /** 未在搜索 */
    Idle,
    /** 启动 HTTP / 绑定 Wi‑Fi，尚未扫网 */
    Preparing,
    /** 子网 HTTP 扫描进行中 */
    Scanning,
    /** 失败，可点刷新重试 */
    Failed,
}
