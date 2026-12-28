package zhiqiu.app.fileharbor.ui.screen.filelist

/**
 * 文件打开导航接口，由 FileActionDispatcher 使用来打开各种类型的文件
 */
interface FileNavigator {
    fun openTextFile(path: String)
    fun openDiff(leftPath: String, rightPath: String)
    fun openAndroidXml(filePath: String, apkPath: String, entryName: String)
    fun openImageFile(imagePaths: List<String>, initialIndex: Int)
    fun openDexViewer(dexFiles: List<String>, archiveContext: zhiqiu.app.fileharbor.ui.screen.dexviewer.DexArchiveContext? = null)
    fun openSoFile(path: String)
    fun openArscFile(path: String)
    fun openAbcFile(path: String)
    fun openSqliteFile(path: String)
    fun requestDexMerge(directory: String)
}
