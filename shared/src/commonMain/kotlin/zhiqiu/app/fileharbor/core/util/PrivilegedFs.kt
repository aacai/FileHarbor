package zhiqiu.app.fileharbor.core.util

import zhiqiu.app.fileharbor.domain.model.FileInfo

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

/**
 * 列举文件系统的并列根（Windows 磁盘盘符）。非 Windows 平台返回空列表。
 * 供「此电脑」虚拟根使用，条目 path 可直接交给普通本地文件流程导航。
 */
expect fun listFileSystemRoots(): List<FileInfo>

/**
 * 当目录不可列时，给出平台相关的诊断标记，供 UI 展示准确提示。
 *
 * @return `ROOT_ONLY`：目录属于 root 且当前用户无 POSIX 读权限；
 *         `TCC`：Unix 权限正常但被系统隐私限制拦截；
 *         `ANDROID` / `DESKTOP`：平台通用提示；其他情况返回 null。
 */
expect fun describePermissionProblem(path: String): String?

/**
 * 返回一条用户可复制到终端执行的命令，用于以 root 启动桌面应用。
 * 移动端返回 null。
 */
expect fun rootLaunchCommand(): String?

/**
 * 进入文件列表页时尝试申请平台特权访问（Android 为 Shizuku 授权，桌面无操作）。
 */
expect fun requestPrivilegedAccess()
