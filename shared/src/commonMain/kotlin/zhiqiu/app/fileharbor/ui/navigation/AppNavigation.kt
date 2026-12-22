package zhiqiu.app.fileharbor.ui.navigation

import androidx.compose.runtime.staticCompositionLocalOf
import zhiqiu.app.fileharbor.data.DbManagerRepository
import zhiqiu.app.fileharbor.data.FtpMountRepository
import zhiqiu.app.fileharbor.data.KeystoreRepository
import zhiqiu.app.fileharbor.data.SettingsRepository
import zhiqiu.app.fileharbor.ui.theme.ThemeAnimationState

val LocalSettingsRepository = staticCompositionLocalOf<SettingsRepository> {
    error("No SettingsRepository provided")
}

val LocalKeystoreRepository = staticCompositionLocalOf<KeystoreRepository> {
    error("No KeystoreRepository provided")
}

val LocalFtpMountRepository = staticCompositionLocalOf<FtpMountRepository> {
    error("No FtpMountRepository provided")
}

val LocalDbManagerRepository = staticCompositionLocalOf<DbManagerRepository> {
    error("No DbManagerRepository provided")
}

val LocalOnRecreate = staticCompositionLocalOf<() -> Unit> {
    {}
}

val LocalThemeAnimationState = staticCompositionLocalOf<ThemeAnimationState> {
    error("No ThemeAnimationState provided")
}
