package zhiqiu.app.fileharbor.domain.model

/** 条目隐藏的来源：点前缀名称与系统隐藏属性互不替代。 */
enum class HiddenKind {
    NONE,
    DOT_PREFIX,
    OS_ATTRIBUTE,
}

data class FileInfo(
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long,
    val isDirectory: Boolean,
    val mimeType: String,
    /** 本地文件系统读取到的隐藏属性；远端/压缩包条目留空，由名称前缀兜底。 */
    val hiddenKind: HiddenKind = HiddenKind.NONE,
    /** 磁盘分区总容量（字节）；仅「此电脑」盘符条目有值。 */
    val totalSpace: Long? = null,
    /** 磁盘分区空闲容量（字节）；仅「此电脑」盘符条目有值。 */
    val freeSpace: Long? = null,
) {
    /** 点前缀隐藏（如 `.gitignore`），「..」返回上级行不算。 */
    val isHiddenByName: Boolean
        get() = name.startsWith(".") && name != ".."

    /** 系统属性隐藏（如 Windows 隐藏属性），与名称无关。 */
    val isHiddenByAttribute: Boolean
        get() = hiddenKind == HiddenKind.OS_ATTRIBUTE

    /** 两种隐藏形式都算隐藏项，文件和文件夹一视同仁。 */
    val isHidden: Boolean
        get() = isHiddenByName || isHiddenByAttribute
}
