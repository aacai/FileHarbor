package zhiqiu.app.fileobservers.core.util

import zhiqiu.app.fileobservers.domain.model.FileInfo

/**
 * 当普通 [java.io.File.listFiles] 因权限/沙盒/平台限制返回 null（或不可列）时的回退列举。
 *
 * 各平台自行实现，common 不依赖具体提权手段：
 * - Android：Shizuku / su / 根目录名探测
 * - Desktop：盘符根、NIO/shell、常见特殊文件夹探测
 *
 * @return 成功列举的条目；无法回退时返回 null（调用方应视为无权限，勿当成空目录）。
 */
expect fun tryFallbackListDirectory(path: String): List<FileInfo>?
