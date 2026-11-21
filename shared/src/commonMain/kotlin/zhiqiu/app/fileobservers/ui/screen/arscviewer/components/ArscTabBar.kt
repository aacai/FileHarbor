package zhiqiu.app.fileobservers.ui.screen.arscviewer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import zhiqiu.app.fileobservers.ui.m3.FilterChip
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.Surface
import zhiqiu.app.fileobservers.ui.m3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import zhiqiu.app.fileobservers.ui.screen.arscviewer.ArscTab

@Composable
fun ArscTabBar(
    currentTab: ArscTab,
    onTabSelected: (ArscTab) -> Unit
) {
    Surface(
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArscTab.entries.forEach { tab ->
                FilterChip(
                    selected = currentTab == tab,
                    onClick = { onTabSelected(tab) },
                    label = { Text(tab.label) }
                )
            }
        }
    }
}
