package zhiqiu.app.fileobservers.ui.screen.filelist

/**
 * 文件打开导航接口，由 FileActionDispatcher 使用来打开各种类型的文件
 */
interface FileNavigator {
    fun openTextFile(path: String)
    fun openAndroidXml(filePath: String, apkPath: String, entryName: String)
    fun openImageFile(imagePaths: List<String>, initialIndex: Int)
    fun openDexViewer(dexFiles: List<String>, archiveContext: zhiqiu.app.fileobservers.ui.screen.dexviewer.DexArchiveContext? = null)
    fun openSoFile(path: String)
    fun openArscFile(path: String)
    fun controlFlowObfuscate(dexFiles: List<String>, apkPath: String?)
    fun requestDexMerge(directory: String)
    fun openVideoFile(path: String)
}