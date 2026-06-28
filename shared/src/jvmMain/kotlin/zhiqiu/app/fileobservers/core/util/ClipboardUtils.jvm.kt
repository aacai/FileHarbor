package zhiqiu.app.fileobservers.core.util

import androidx.compose.ui.platform.ClipEntry

actual fun String.toClipEntry(): ClipEntry =
    ClipEntry(java.awt.datatransfer.StringSelection(this))
