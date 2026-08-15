package zhiqiu.app.fileobservers.platform

/**
 * 根据操作系统与终端类型，解析「在指定目录打开终端」的命令行参数。
 * 纯函数，便于单测；actual 的 [zhiqiu.app.fileobservers.openTerminal] 据此执行。
 *
 * @return 命令行参数列表（可直接交给 ProcessBuilder），不支持/非法时返回 null。
 *         注意：FTP/SFTP 等非本地路径应在调用方（openTerminal）判定为不支持，这里仅负责拼命令。
 */
fun resolveTerminalCommand(osName: String, terminalType: String, path: String): List<String>? {
    if (path.isBlank()) return null
    val os = osName.lowercase()
    return when {
        os.contains("mac") || os.contains("darwin") ->
            listOf("open", "-a", "Terminal", path)
        os.contains("win") -> {
            when (terminalType) {
                "powershell" ->
                    listOf(
                        "powershell",
                        "-NoExit",
                        "-Command",
                        "Set-Location -Path '$path'",
                    )
                else ->
                    listOf("cmd", "/c", "start", "cmd", "/k", "cd /d $path")
            }
        }
        else ->
            listOf("x-terminal-emulator", "--working-directory", path)
    }
}
