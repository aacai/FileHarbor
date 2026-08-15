package zhiqiu.app.fileobservers.ui.screen.filelist

/** 返回键状态机的决策结果。 */
internal enum class BackDecision {
    /** 关闭抽屉 */
    CloseDrawer,

    /** 清空当前面板选中 */
    ClearSelection,

    /** 上一级目录 / 退出压缩包 */
    NavigateUp,

    /** 第一次按返回：提示再按一次退出 */
    ShowExitToast,

    /** 第二次按返回：退出应用 */
    FinishApp,

    /** 无操作（不处理抽屉/退出时且无其他动作） */
    Ignore,
}

/**
 * 返回键状态机纯决策函数（无副作用，便于测试）。
 *
 * 优先级：关抽屉 → 清选择 → 上一级 → 双击退出。
 *
 * @param handleDrawer 是否参与「关抽屉」分支（仅 Android 系统返回处理，桌面键盘键不处理）
 * @param handleExit 是否参与「双击退出」分支（Backspace/Escape 不参与，避免误退）
 */
internal fun decideBackAction(
    drawerOpen: Boolean,
    hasSelection: Boolean,
    canNavigateUp: Boolean,
    lastBackPressedAt: Long,
    now: Long,
    exitDelayMs: Long = 2000L,
    handleDrawer: Boolean = true,
    handleExit: Boolean = true,
): BackDecision {
    return when {
        handleDrawer && drawerOpen -> BackDecision.CloseDrawer
        hasSelection -> BackDecision.ClearSelection
        canNavigateUp -> BackDecision.NavigateUp
        !handleExit -> BackDecision.Ignore
        now - lastBackPressedAt <= exitDelayMs -> BackDecision.FinishApp
        else -> BackDecision.ShowExitToast
    }
}
