package zhiqiu.app.fileobservers.ui.navigation

import androidx.compose.runtime.staticCompositionLocalOf
import zhiqiu.app.fileobservers.data.KeystoreRepository
import zhiqiu.app.fileobservers.data.SettingsRepository

val LocalSettingsRepository = staticCompositionLocalOf<SettingsRepository> {
    error("No SettingsRepository provided")
}

val LocalKeystoreRepository = staticCompositionLocalOf<KeystoreRepository> {
    error("No KeystoreRepository provided")
}

val LocalOnRecreate = staticCompositionLocalOf<() -> Unit> {
    {}
}