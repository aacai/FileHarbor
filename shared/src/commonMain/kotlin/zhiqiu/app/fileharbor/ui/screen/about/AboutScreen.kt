package zhiqiu.app.fileharbor.ui.screen.about
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.about_app
import fileharbor.shared.generated.resources.about_opensource_licenses
import fileharbor.shared.generated.resources.about_opensource_licenses_summary
import fileharbor.shared.generated.resources.about_title
import fileharbor.shared.generated.resources.app_name
import fileharbor.shared.generated.resources.editor_back
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Folder
import zhiqiu.app.fileharbor.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.m3.Scaffold
import zhiqiu.app.fileharbor.ui.basic.Surface
import zhiqiu.app.fileharbor.ui.m3.TopAppBar
import androidx.compose.runtime.*
import fileharbor.shared.generated.resources.update_check
import fileharbor.shared.generated.resources.update_version
import zhiqiu.app.fileharbor.APP_VERSION
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreenContent(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
var showUpdate by remember { mutableStateOf(false) }
Scaffold(
            topBar = {
                TopAppBar(
                    title = { BasicText(
                        text = stringResource(Res.string.about_title),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.editor_back)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppLogo()
                    Spacer(modifier = Modifier.height(20.dp))
                    BasicText(
                        text = stringResource(Res.string.app_name),
                        style = OinkTheme.textStyles.h4.copy(color = LocalContentColor.current)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    BasicText(
                        text = stringResource(Res.string.about_app),
                        modifier = Modifier.padding(horizontal = 40.dp),
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2, textAlign = TextAlign.Center)
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = OinkTheme.colors.raised,
                    tonalElevation = 1.dp
                ) {
                    Column {
                    AboutItemRow(
                        icon = Icons.Default.SystemUpdate,
                        title = stringResource(Res.string.update_check),
                        summary = stringResource(Res.string.update_version, APP_VERSION),
                        onClick = { showUpdate = true }
                    )
                    AboutItemRow(
                        icon = Icons.Default.Code,
                        title = stringResource(Res.string.about_opensource_licenses),
                        summary = stringResource(Res.string.about_opensource_licenses_summary),
                        onClick = onOpenLicenses
                    )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
            }
        }
    if (showUpdate) UpdateDialog(onDismiss = { showUpdate = false })
}

@Composable
private fun AppLogo() {
    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF42A5F5), Color(0xFF1565C0))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Folder,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(40.dp)
        )
    }
}

@Composable
private fun AboutItemRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = OinkTheme.colors.accentSoft
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OinkTheme.colors.accentText,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = OinkTheme.textStyles.bodyLarge.copy(color = LocalContentColor.current)
            )
            BasicText(
                text = summary,
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = OinkTheme.colors.text2
        )
    }
}
