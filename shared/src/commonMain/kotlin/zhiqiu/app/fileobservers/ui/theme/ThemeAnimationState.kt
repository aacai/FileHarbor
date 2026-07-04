package zhiqiu.app.fileobservers.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import zhiqiu.app.fileobservers.data.SettingsRepository

class ThemeAnimationState(
    private val scope: CoroutineScope,
    private val settingsRepository: SettingsRepository
) {
    private val _isAnimating = mutableStateOf(false)
    val isAnimating: Boolean by _isAnimating

    private val _progress = mutableStateOf(0f)
    val progress: Float by _progress

    private val _origin = mutableStateOf(Offset.Zero)
    val origin: Offset by _origin

    private val _oldDark = mutableStateOf(false)
    val oldDark: Boolean by _oldDark

    fun startAnimation(
        buttonPosition: Offset,
        currentDark: Boolean
    ) {
        if (_isAnimating.value) return

        _origin.value = buttonPosition
        _oldDark.value = currentDark
        _isAnimating.value = true
        _progress.value = 0f

        scope.launch {
            val targetMode = if (currentDark) SettingsRepository.VALUE_LIGHT else SettingsRepository.VALUE_DARK
            settingsRepository.setDarkMode(targetMode)
            val anim = Animatable(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600)
            ) {
                _progress.value = value
            }
            _isAnimating.value = false
        }
    }
}
