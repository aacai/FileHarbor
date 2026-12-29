package zhiqiu.app.fileharbor.ohos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.graphics.toArgb
import com.tencent.kuikly.core.module.SharedPreferencesModule
import fileharbor.shared.generated.resources.Res
import org.jetbrains.compose.resources.StringResource
import zhiqiu.applewidgets.kmp.oink.theme.OinkAccent
import zhiqiu.applewidgets.kmp.oink.theme.oinkDarkColors
import zhiqiu.applewidgets.kmp.oink.theme.oinkLightColors

internal enum class Appearance(val label: StringResource) {
    System(Res.string.settings_dark_mode_follow_system),
    Light(Res.string.settings_dark_mode_light),
    Dark(Res.string.settings_dark_mode_dark),
}

internal object OhosTheme {
    private const val preference = "fileharbor.appearance"
    private val day = oinkLightColors(OinkAccent.Blue)
    private val night = oinkDarkColors(OinkAccent.Blue)
    var systemDark by mutableStateOf(false)
    var appearance by mutableStateOf(Appearance.System)
        private set
    val colors get() = if (appearance == Appearance.Dark || appearance == Appearance.System && systemDark) night else day

    fun load(prefs: SharedPreferencesModule) {
        val saved = prefs.getString(preference)
        appearance = Appearance.entries.firstOrNull { it.name == saved } ?: Appearance.System
    }

    fun choose(value: Appearance, prefs: SharedPreferencesModule) {
        prefs.setString(preference, value.name)
        appearance = value
    }
}

internal val Color.dslArgb: Long get() = toArgb().toLong() and 0xffffffffL
