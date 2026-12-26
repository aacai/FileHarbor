package zhiqiu.app.fileharbor.ui.screen.filelist.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.directory_picker_go_up
import fileharbor.shared.generated.resources.search_scope_empty
import fileharbor.shared.generated.resources.search_scope_picker_title
import fileharbor.shared.generated.resources.search_scope_use_this
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.ui.basic.Surface
import zhiqiu.app.fileharbor.ui.component.AppDialog
import zhiqiu.app.fileharbor.ui.component.DialogTextButton
import zhiqiu.app.fileharbor.ui.component.DialogTitle
import zhiqiu.app.fileharbor.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.LocalContentColor
import zhiqiu.app.fileharbor.ui.util.FileTypeIcons
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

@Composable
internal fun SearchScopePickerDialog(
    initialPath: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var currentPath by remember { mutableStateOf(initialPath) }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(currentPath) {
        isLoading = true
        entries = withContext(Dispatchers.IO) {
            File(currentPath)
                .listFiles()
                ?.filter { !it.name.startsWith(".") }
                ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                ?: emptyList()
        }
        isLoading = false
    }

    AppDialog(
        onDismiss = onDismiss,
        widthFraction = 0.92f,
        maxWidth = 560.dp,
        title = { DialogTitle(stringResource(Res.string.search_scope_picker_title)) },
        buttons = {
            DialogTextButton(
                label = stringResource(Res.string.cancel),
                onClick = onDismiss
            )
            DialogTextButton(
                label = stringResource(Res.string.search_scope_use_this),
                onClick = { onSelect(currentPath) }
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = OinkTheme.colors.well,
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicText(
                    text = currentPath,
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(vertical = 24.dp)
                        .align(Alignment.CenterHorizontally)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    val parent = File(currentPath).parentFile
                    if (parent != null) {
                        item(key = "..") {
                            ScopeEntryRow(
                                name = stringResource(Res.string.directory_picker_go_up),
                                isDirectory = true,
                                onClick = { currentPath = parent.absolutePath }
                            )
                        }
                    }
                    if (entries.isEmpty()) {
                        item(key = "empty") {
                            BasicText(
                                text = stringResource(Res.string.search_scope_empty),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2, textAlign = TextAlign.Center)
                            )
                        }
                    } else {
                        items(entries, key = { it.absolutePath }) { f ->
                            ScopeEntryRow(
                                name = f.name,
                                isDirectory = f.isDirectory,
                                onClick = { if (f.isDirectory) currentPath = f.absolutePath }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeEntryRow(
    name: String,
    isDirectory: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isDirectory) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Icon(
            imageVector = FileTypeIcons.iconFor(name, isDirectory = isDirectory),
            contentDescription = null,
            tint = if (isDirectory) OinkTheme.colors.accent
            else OinkTheme.colors.text2,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        BasicText(
            text = name,
            modifier = Modifier.weight(1f),
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
