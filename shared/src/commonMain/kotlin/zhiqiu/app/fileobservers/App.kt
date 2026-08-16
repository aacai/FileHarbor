package zhiqiu.app.fileobservers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import zhiqiu.app.fileobservers.data.KeystoreRepository
import zhiqiu.app.fileobservers.data.SettingsRepository
import zhiqiu.app.fileobservers.ui.component.CustomToastHost
import zhiqiu.app.fileobservers.ui.navigation.LocalKeystoreRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalSettingsRepository
import zhiqiu.app.fileobservers.ui.navigation.LocalThemeAnimationState
import zhiqiu.app.fileobservers.ui.navigation.LocaleProvider
import zhiqiu.app.fileobservers.ui.screen.filelist.FileListScreen
import zhiqiu.app.fileobservers.ui.theme.FileObserversTheme
import zhiqiu.app.fileobservers.ui.theme.ThemeAnimationState
import zhiqiu.app.fileobservers.ui.theme.rememberTitleBarContentInset

@Composable
fun App(
    settingsRepository: SettingsRepository = SettingsRepository(),
    keystoreRepository: KeystoreRepository = KeystoreRepository()
) {
    // 必须在渲染主题相关 UI 之前完成设置加载，否则首次组合/页面重建时
    // darkMode 仍处于初始的 FOLLOW_SYSTEM，若系统此刻未上报夜间模式，
    // 文件列表会以浅色主题渲染（黑色文本），直到 loadSettings 完成后才切回。
    // 这就是“夜间模式下偶现文件文本为黑色”的根因。
    var settingsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        runCatching { settingsRepository.loadSettings() }
        settingsLoaded = true
    }

    val useDesktopUi by settingsRepository.useDesktopUi.collectAsState(initial = SettingsRepository.VALUE_FALSE)
    val language by settingsRepository.language.collectAsState(initial = SettingsRepository.VALUE_FOLLOW_SYSTEM)
    val coroutineScope = rememberCoroutineScope()
    val animationState = remember(coroutineScope, settingsRepository) {
        ThemeAnimationState(coroutineScope, settingsRepository)
    }

    CompositionLocalProvider(
        LocalSettingsRepository provides settingsRepository,
        LocalKeystoreRepository provides keystoreRepository,
        LocalThemeAnimationState provides animationState
    ) {
        // 跟随设置中的语言：提供 Locale/语言代码，并在语言变化时用 key 重新挂载整棵 UI，
        // 强制所有已组合的 stringResource 重读新语言，无需手动重进页面。
        LocaleProvider(languageCode = language) {
            key(language) {
                FileObserversTheme(settingsRepository = settingsRepository) {
                    // macOS 桌面端启用透明标题栏后返回顶部内边距（其它平台为 0）。
                    // 外层 Box 用 App 背景色铺满整窗（含标题栏区域），使标题栏颜色=App 背景色；
                    // 内层内容再向下偏移该内边距，避开原生红绿灯按钮。
                    val topInset = rememberTitleBarContentInset()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topInset)
                        ) {
                            if (settingsLoaded) {
                                Navigator(FileListScreen()) { CurrentScreen() }
                            } else {
                                // 设置未加载完成前不渲染文件列表，避免以错误主题短暂显示黑色文本
                                Box(modifier = Modifier.fillMaxSize())
                            }
                            // 全局 Toast：必须叠在 Navigator 之后，才能盖住各页面
                            CustomToastHost()
                        }
                    }
                }
            }
        }
    }
}
