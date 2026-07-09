package zhiqiu.app.fileobservers.core.lan.discovery

import java.net.HttpURLConnection
import java.net.URL

internal actual fun openLanConnection(url: URL): HttpURLConnection {
    return url.openConnection() as HttpURLConnection
}
