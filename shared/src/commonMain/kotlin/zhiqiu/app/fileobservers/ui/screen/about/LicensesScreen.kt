package zhiqiu.app.fileobservers.ui.screen.about
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.editor_back
import fileobserverskm.shared.generated.resources.licenses_title
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.basic.Surface
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreenContent(
    onBack: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { BasicText(
                        text = stringResource(Res.string.licenses_title),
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(innerPadding)
                    .navigationBarsPadding()
            ) {
                itemsIndexed(
                    items = openSourceProjects,
                    key = { _, project -> project.url }
                ) { index, project ->
                    LicenseItem(
                        project = project,
                        index = index,
                        onClick = { uriHandler.openUri(project.url) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 72.dp)
                    )
                }
            }
        }
}

@Composable
private fun LicenseItem(
    project: OpenSourceProject,
    index: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProjectBadge(name = project.name, index = index)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = project.name,
                    modifier = Modifier.weight(1f, fill = false),
                    style = OinkTheme.textStyles.label.copy(color = LocalContentColor.current),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                LicenseBadge(license = project.license)
            }
            Spacer(modifier = Modifier.height(2.dp))
            BasicText(
                text = project.author,
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BasicText(
                text = project.url,
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.accent),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = OinkTheme.colors.text2
        )
    }
}

@Composable
private fun ProjectBadge(
    name: String,
    index: Int
) {
    val (container, content) = when (index % 3) {
        0 -> OinkTheme.colors.accentSoft to
            OinkTheme.colors.accentText
        1 -> OinkTheme.colors.well to
            OinkTheme.colors.text
        else -> OinkTheme.colors.accentTint to
            OinkTheme.colors.accentText
    }
    Surface(
        shape = CircleShape,
        color = container
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = name.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
                style = OinkTheme.textStyles.h4.copy(color = content)
            )
        }
    }
}

@Composable
private fun LicenseBadge(license: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = OinkTheme.colors.well
    ) {
        BasicText(
            text = license,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2),
            maxLines = 1
        )
    }
}
