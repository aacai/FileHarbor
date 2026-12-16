package zhiqiu.app.fileharbor.core.update

import android.os.Build
import zhiqiu.app.fileharbor.getApplicationContext

internal actual fun updatePackageKind(): String =
    "android-" + when (Build.SUPPORTED_ABIS.firstOrNull()) {
        "arm64-v8a" -> "arm64"
        "x86_64" -> "x64"
        else -> "other"
    }

internal actual fun updateDirectory(): String = java.io.File(checkNotNull(getApplicationContext()).filesDir, "updates").absolutePath
