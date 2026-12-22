package zhiqiu.app.fileharbor.ui.screen.filelist

import zhiqiu.app.fileharbor.core.saf.isSafPath
import zhiqiu.app.fileharbor.core.util.FtpPathUtils
import zhiqiu.app.fileharbor.core.util.VirtualRootPaths
import zhiqiu.app.fileharbor.domain.model.FileInfo
import java.io.File

/**
 * 单一子目录链自动深入的纯逻辑：只处理普通本地目录，虚拟根 / FTP / SAF 不参与。
 */
internal object AutoDescendLogic {
    private const val MAX_DEPTH = 32

    fun isSupported(path: String): Boolean {
        if (path.isBlank()) return false
        if (VirtualRootPaths.isComputer(path) || VirtualRootPaths.isWindowsDriveRoot(path)) return false
        if (FtpPathUtils.isFtpPath(path) || isSafPath(path)) return false
        return File(path).parent != null
    }

    /**
     * 沿「仅有一个条目且该条目是目录」的链向下走，返回最内层目录。
     * [childrenOf] 需返回已按当前显示偏好过滤的条目；读目录失败时停在上一层。
     */
    fun resolve(startPath: String, childrenOf: (String) -> List<FileInfo>): String {
        var current = startPath
        val visited = HashSet<String>()
        for (ignored in 0 until MAX_DEPTH) {
            if (!visited.add(current)) break
            val children = try {
                childrenOf(current)
            } catch (_: Exception) {
                break
            }
            if (children.size != 1) break
            val only = children.single()
            if (!only.isDirectory) break
            val next = only.path.trimEnd('/', '\\')
            // 防御符号链接回环；同时避免把 Windows 盘符根裁剪坏
            if (next.isBlank() || next == current || next in visited) break
            current = next
        }
        return current
    }
}
