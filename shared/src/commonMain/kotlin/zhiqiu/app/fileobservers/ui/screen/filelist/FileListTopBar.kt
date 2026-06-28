package zhiqiu.app.fileobservers.ui.screen.filelist

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.close_search
import fileobserverskm.shared.generated.resources.search_files
import fileobserverskm.shared.generated.resources.sort_by_name
import fileobserverskm.shared.generated.resources.sort_by_size
import fileobserverskm.shared.generated.resources.sort_by_time
import fileobserverskm.shared.generated.resources.close
import fileobserverskm.shared.generated.resources.file_manager
import fileobserverskm.shared.generated.resources.menu
import fileobserverskm.shared.generated.resources.parent_dir
import fileobserverskm.shared.generated.resources.search
import fileobserverskm.shared.generated.resources.sort
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import zhiqiu.app.fileobservers.core.util.SortConfig
import zhiqiu.app.fileobservers.core.util.SortField
import zhiqiu.app.fileobservers.core.util.SortOrder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileListTopBar(
    panelState: PanelState,
    onMenuClick: () -> Unit,
    onNavigateUp: () -> Unit,
    onSearch: (String) -> Unit,
    onSort: (SortConfig) -> Unit,
    sortConfig: SortConfig,
    onScanQrClick: () -> Unit = {}
) {
    var isSearchExpanded by remember { mutableStateOf(false) }
    var isSortExpanded by remember { mutableStateOf(false) }
    val strFileManager = stringResource(Res.string.file_manager)
    val strSearchFiles = stringResource(Res.string.search_files)
    val strMenu = stringResource(Res.string.menu)
    val strParentDir = stringResource(Res.string.parent_dir)
    val strSearch = stringResource(Res.string.search)
    val strCloseSearch = stringResource(Res.string.close_search)
    val strSort = stringResource(Res.string.sort)

    TopAppBar(
        title = {
            if (isSearchExpanded) {
                TextField(
                    value = panelState.searchQuery,
                    onValueChange = onSearch,
                    placeholder = { Text(strSearchFiles) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = panelState.path.ifBlank { strFileManager },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, contentDescription = strMenu)
            }
        },
        actions = {
            if (!isSearchExpanded) {
                IconButton(onClick = onNavigateUp) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strParentDir)
                }
                IconButton(onClick = { isSearchExpanded = true }) {
                    Icon(Icons.Default.Search, contentDescription = strSearch)
                }
            } else {
                IconButton(onClick = {
                    isSearchExpanded = false
                    onSearch("")
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strCloseSearch)
                }
            }
            IconButton(onClick = { isSortExpanded = !isSortExpanded }) {
                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = strSort)
            }
            IconButton(onClick = onScanQrClick) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR")
            }
            DropdownMenu(
                expanded = isSortExpanded,
                onDismissRequest = { isSortExpanded = false }
            ) {
                SortMenuItems(
                    currentConfig = sortConfig,
                    onSortChange = { config ->
                        onSort(config)
                        isSortExpanded = false
                    }
                )
            }
        }
    )
}

@Composable
private fun SortMenuItems(
    currentConfig: SortConfig,
    onSortChange: (SortConfig) -> Unit
) {
    val strName = stringResource(Res.string.sort_by_name)
    val strSize = stringResource(Res.string.sort_by_size)
    val strTime = stringResource(Res.string.sort_by_time)

    DropdownMenuItem(
        text = { Text(strName) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.NAME) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.NAME, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.NAME) }
    )
    DropdownMenuItem(
        text = { Text(strSize) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.SIZE) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.SIZE, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.SIZE) }
    )
    DropdownMenuItem(
        text = { Text(strTime) },
        onClick = {
            val newOrder = if (currentConfig.field == SortField.LAST_MODIFIED) {
                if (currentConfig.order == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING
            } else SortOrder.ASCENDING
            onSortChange(SortConfig(SortField.LAST_MODIFIED, newOrder))
        },
        trailingIcon = { SortIndicator(currentConfig, SortField.LAST_MODIFIED) }
    )
}

@Composable
private fun SortIndicator(currentConfig: SortConfig, field: SortField) {
    if (currentConfig.field == field) {
        val arrow = if (currentConfig.order == SortOrder.ASCENDING) "↑" else "↓"
        Text(arrow, style = MaterialTheme.typography.bodySmall)
    }
}
