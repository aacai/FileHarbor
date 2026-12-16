package zhiqiu.app.fileharbor.core.util

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Sample a newly created destination while the platform copy or native download is writing it. */
internal suspend fun <T> trackFileGrowth(
    file: File,
    onBytes: (Long) -> Unit,
    transfer: suspend () -> T,
): T = coroutineScope {
    var reported = 0L
    fun report() {
        val bytes = file.length()
        if (bytes > reported) {
            onBytes(bytes - reported)
            reported = bytes
        }
    }
    val sampler = launch(Dispatchers.IO) {
        while (isActive) {
            delay(250)
            report()
        }
    }
    val result = try {
        transfer()
    } finally {
        sampler.cancelAndJoin()
    }
    report()
    result
}
