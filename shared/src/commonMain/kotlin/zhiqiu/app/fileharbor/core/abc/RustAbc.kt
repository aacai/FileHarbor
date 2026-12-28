package zhiqiu.app.fileharbor.core.abc

import java.io.File

/**
 * 方舟字节码（.abc）反编译桥：erek-abc（Apache-2.0，纯 Safe Rust）经 JNI 加载。
 * Android / Desktop 共用同一份 libfileharbor_abc，与鸿蒙端 fh_apk_rs 共用同一套解析逻辑。
 */
internal object RustAbc {
    val available: Boolean by lazy {
        try {
            val path = System.getProperty("fileharbor.rustAbcLibrary")
            val bundled = System.getProperty("compose.application.resources.dir")
                ?.let { File(it, System.mapLibraryName("fileharbor_abc")) }
                ?.takeIf(File::isFile)
            when {
                !path.isNullOrBlank() -> System.load(File(path).absolutePath)
                bundled != null -> System.load(bundled.absolutePath)
                else -> System.loadLibrary("fileharbor_abc")
            }
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    external fun abcInfo(path: String): String
    external fun abcDisasm(path: String, filter: String): String
    external fun abcExport(path: String, outPath: String): String
    external fun abcAssemble(paPath: String, outPath: String): String
    external fun abcMethods(path: String, filter: String): String
    external fun abcPatch(path: String, patches: String, outPath: String): String
}
