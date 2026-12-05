package zhiqiu.app.fileobservers.ui.navigation

import androidx.compose.runtime.staticCompositionLocalOf
import zhiqiu.app.fileobservers.data.FtpMountRepository
import zhiqiu.app.fileobservers.data.KeystoreRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.theme.ThemeAnimationState

val LocalSettingsRepository = staticCompositionLocalOf<SettingsRepository> {
    error("No SettingsRepository provided")
}

val LocalKeystoreRepository = staticCompositionLocalOf<KeystoreRepository> {
    error("No KeystoreRepository provided")
}

val LocalFtpMountRepository = staticCompositionLocalOf<FtpMountRepository> {
    error("No FtpMountRepository provided")
}

val LocalOnRecreate = staticCompositionLocalOf<() -> Unit> {
    {}
}

val LocalThemeAnimationState = staticCompositionLocalOf<ThemeAnimationState> {
    error("No ThemeAnimationState provided")
}
