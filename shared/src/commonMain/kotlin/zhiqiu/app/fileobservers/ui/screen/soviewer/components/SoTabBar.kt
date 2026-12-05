package zhiqiu.app.fileobservers.ui.screen.soviewer.components
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import zhiqiu.app.fileobservers.ui.m3.FilterChip
import zhiqiu.app.fileobservers.ui.basic.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.so_tab_deps
import fileobserverskm.shared.generated.resources.so_tab_hex
import fileobserverskm.shared.generated.resources.so_tab_overview
import fileobserverskm.shared.generated.resources.so_tab_sections
import fileobserverskm.shared.generated.resources.so_tab_symbols
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.screen.soviewer.SoTab

@Composable
fun SoTabBar(
    currentTab: SoTab,
    onTabSelected: (SoTab) -> Unit,
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SoTab.entries.forEach { tab ->
                FilterChip(
                    selected = currentTab == tab,
                    onClick = { onTabSelected(tab) },
                    label = {
                        BasicText(
                            text = when (tab) {
                                SoTab.OVERVIEW -> stringResource(Res.string.so_tab_overview)
                                SoTab.HEX -> stringResource(Res.string.so_tab_hex)
                                SoTab.SYMBOLS -> stringResource(Res.string.so_tab_symbols)
                                SoTab.SECTIONS -> stringResource(Res.string.so_tab_sections)
                                SoTab.DEPENDENCIES -> stringResource(Res.string.so_tab_deps)
                            },
                            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                        )
                    },
                )
            }
        }
    }
}
