package zhiqiu.app.fileobservers.ui.navigation

import androidx.navigation.NavController

/**
 * 安全返回：返回栈没有上一层（已在根页 / 点太快连 pop）时直接取消，
 * 避免把 startDestination 也弹出导致 NavHost 空白。
 *
 * @return true 表示确实弹出了一层；false 表示已在栈底、未改动栈。
 */
fun NavController.popBackStackIfPossible(): Boolean {
    if (previousBackStackEntry == null) return false
    return popBackStack()
}
