package zhiqiu.app.fileobservers.ui.screen.soviewer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.so_discard
import fileobserverskm.shared.generated.resources.so_no_dynamic
import fileobserverskm.shared.generated.resources.so_no_sections
import fileobserverskm.shared.generated.resources.so_no_symbols
import fileobserverskm.shared.generated.resources.so_save
import fileobserverskm.shared.generated.resources.so_save_exit
import fileobserverskm.shared.generated.resources.so_save_message
import fileobserverskm.shared.generated.resources.so_save_title
import fileobserverskm.shared.generated.resources.so_saving
import fileobserverskm.shared.generated.resources.so_search_symbols
import fileobserverskm.shared.generated.resources.so_unsaved_message
import fileobserverskm.shared.generated.resources.so_unsaved_title
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.ElfProgram
import zhiqiu.app.fileobservers.core.util.ElfSection
import zhiqiu.app.fileobservers.core.util.ElfSymbol
import zhiqiu.app.fileobservers.core.util.formatFileSize
import zhiqiu.app.fileobservers.ui.component.AppDialog
import zhiqiu.app.fileobservers.ui.component.ConfirmDialog
import zhiqiu.app.fileobservers.ui.component.DialogTextButton
import zhiqiu.app.fileobservers.ui.component.DialogTitle
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.soviewer.components.HexEditorPanel
import zhiqiu.app.fileobservers.ui.screen.soviewer.components.SoTabBar
import zhiqiu.app.fileobservers.ui.screen.soviewer.components.SoTopBar

data class SoViewerScreen(
    val soPath: String
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        SoViewerScreenContent(
            soPath = soPath,
            onBack = { navigator.pop() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoViewerScreenContent(
    soPath: String,
    onBack: () -> Unit,
    viewModel: SoViewerViewModel = remember { SoViewerViewModel() },
) {
    val state by viewModel.state.collectAsState()
    val toastState = rememberCustomToastState()
    var showSaveDialog by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var exitAfterSave by remember { mutableStateOf(false) }

    val handleBack = {
        if (state.isModified) {
            showUnsavedDialog = true
        } else {
            onBack()
        }
    }

    LaunchedEffect(soPath) {
        viewModel.loadSoFile(soPath)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SoViewerViewModel.SoEvent.SaveResult -> {
                    toastState.show(event.message)
                    if (exitAfterSave && !state.isModified) {
                        exitAfterSave = false
                        onBack()
                    } else {
                        exitAfterSave = false
                    }
                }
            }
        }
    }

    // 保存成功后若仍标记 modified 可能是时序问题：再监听 patch 清空
    LaunchedEffect(state.isModified, exitAfterSave, state.isSaving) {
        if (exitAfterSave && !state.isModified && !state.isSaving) {
            exitAfterSave = false
            onBack()
        }
    }

    if (showUnsavedDialog) {
        AppDialog(
            onDismiss = { showUnsavedDialog = false },
            title = { DialogTitle(stringResource(Res.string.so_unsaved_title)) },
            buttons = {
                DialogTextButton(
                    label = stringResource(Res.string.cancel),
                    onClick = { showUnsavedDialog = false },
                )
                Spacer(modifier = Modifier.width(8.dp))
                DialogTextButton(
                    label = stringResource(Res.string.so_discard),
                    onClick = {
                        showUnsavedDialog = false
                        onBack()
                    },
                    isDestructive = true,
                )
                Spacer(modifier = Modifier.width(8.dp))
                DialogTextButton(
                    label = stringResource(Res.string.so_save_exit),
                    onClick = {
                        showUnsavedDialog = false
                        exitAfterSave = true
                        viewModel.savePatches()
                    },
                )
            },
        ) {
            Text(
                text = stringResource(Res.string.so_unsaved_message, state.patchCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showSaveDialog) {
        ConfirmDialog(
            title = stringResource(Res.string.so_save_title),
            message =
                stringResource(
                    Res.string.so_save_message,
                    state.patchCount,
                    state.fileName.ifBlank { soPath.substringAfterLast('/') },
                ),
            confirmLabel = stringResource(Res.string.so_save),
            onConfirm = {
                showSaveDialog = false
                viewModel.savePatches()
            },
            onDismiss = { showSaveDialog = false },
            isDestructive = true,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                SoTopBar(
                    fileName = state.fileName,
                    patchCount = state.patchCount,
                    isSaving = state.isSaving,
                    onBack = { handleBack() },
                    onUndo = { viewModel.undoLastPatch() },
                    onSave = { showSaveDialog = true },
                )
            },
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
            ) {
                if (state.isLoading) {
                    MacProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
                }

                state.error?.let { error ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        SelectionContainer {
                            Text(error, color = MaterialTheme.colorScheme.error)
                        }
                    }
                } ?: run {
                    val elf = state.elfFile
                    if (elf != null) {
                        SoTabBar(
                            currentTab = state.activeTab,
                            onTabSelected = { viewModel.setActiveTab(it) },
                        )
                        when (state.activeTab) {
                            SoTab.OVERVIEW -> OverviewTab(state, viewModel)
                            SoTab.HEX -> HexEditorPanel(state, viewModel)
                            SoTab.SYMBOLS -> SymbolsTab(state, viewModel)
                            SoTab.SECTIONS -> SectionsTab(state, viewModel)
                            SoTab.DEPENDENCIES -> DependenciesTab(state)
                        }
                    } else {
                        HexEditorPanel(state, viewModel)
                    }
                }
            }
        }

        if (state.isSaving) {
            Surface(
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 6.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MacProgressIndicator(
                                progress = null,
                                modifier = Modifier.width(160.dp),
                            )
                            Text(
                                text = stringResource(Res.string.so_saving),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewTab(state: SoViewerState, viewModel: SoViewerViewModel) {
    val elf = state.elfFile ?: return
    val header = elf.header

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeader("File Info")
        InfoRow("Name", state.fileName)
        InfoRow("Size", state.fileSize.formatFileSize())
        InfoRow("Class", header.className)
        InfoRow("Endianness", header.endianName)
        InfoRow("OS/ABI", header.osAbiName)
        InfoRow("Type", header.typeName)
        InfoRow("Machine", header.machineName)
        InfoRow("Entry", "0x${header.entry.toString(16)}")

        SectionHeader("Summary")
        val exported = elf.dynamicSymbols.count { it.isExported && it.isFunc }
        val imported = elf.dynamicSymbols.count { it.isImported && it.isFunc }
        val exportedObj = elf.dynamicSymbols.count { it.isExported && it.isObject }
        val importedObj = elf.dynamicSymbols.count { it.isImported && it.isObject }
        InfoRow("Sections", "${elf.sections.size}")
        InfoRow("Segments", "${elf.programs.size}")
        InfoRow("Exported Functions", "$exported")
        InfoRow("Imported Functions", "$imported")
        InfoRow("Exported Objects", "$exportedObj")
        InfoRow("Imported Objects", "$importedObj")
        InfoRow("Needed Libraries", "${elf.neededLibraries.size}")
        elf.soname?.let { InfoRow("SONAME", it) }

        if (elf.programs.isNotEmpty()) {
            SectionHeader("Segments")
            LazyColumn(
                modifier = Modifier.height((elf.programs.size * 48).dp),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                items(elf.programs) { seg ->
                    SegmentRow(seg, onClick = {
                        if (seg.offset > 0) {
                            viewModel.navigateToAddress(seg.offset)
                        }
                    })
                }
            }
        }
    }
}

@Composable
private fun SegmentRow(seg: ElfProgram, onClick: () -> Unit = {}) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = seg.typeName,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = seg.flagsName,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    seg.flags and 1 != 0 -> MaterialTheme.colorScheme.error
                    seg.flags and 2 != 0 -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.width(32.dp)
            )
            Text(
                text = "0x${seg.vaddr.toString(16)}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(96.dp)
            )
            Text(
                text = seg.fileSz.formatFileSize(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(72.dp)
            )
        }
    }
}

@Composable
private fun SymbolsTab(state: SoViewerState, viewModel: SoViewerViewModel) {
    val elf = state.elfFile ?: return
    val symbols = elf.dynamicSymbols.ifEmpty { elf.symbols }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SymbolFilter.entries.forEach { filter ->
                val count = when (filter) {
                    SymbolFilter.ALL -> symbols.size
                    SymbolFilter.EXPORTED -> symbols.count { it.isExported }
                    SymbolFilter.IMPORTED -> symbols.count { it.isImported }
                    SymbolFilter.FUNCTIONS -> symbols.count { it.isFunc }
                    SymbolFilter.OBJECTS -> symbols.count { it.isObject }
                }
                FilterChip(
                    selected = state.symbolFilter == filter,
                    onClick = { viewModel.setSymbolFilter(filter) },
                    label = {
                        Text(
                            "${filter.name.lowercase().replaceFirstChar { it.uppercase() }} ($count)",
                            fontSize = 11.sp
                        )
                    }
                )
            }
        }

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            label = { Text("Search symbols...", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
        )

        val filtered = symbols.filter { sym ->
            val matchesFilter = when (state.symbolFilter) {
                SymbolFilter.ALL -> true
                SymbolFilter.EXPORTED -> sym.isExported
                SymbolFilter.IMPORTED -> sym.isImported
                SymbolFilter.FUNCTIONS -> sym.isFunc
                SymbolFilter.OBJECTS -> sym.isObject
            }
            val matchesSearch = state.searchQuery.isBlank() ||
                sym.name.contains(state.searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch && sym.name.isNotEmpty()
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(Res.string.so_no_symbols), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                items(filtered) { sym ->
                    SymbolRow(sym, onClick = {
                        if (sym.value != 0L) {
                            val section = elf.sections.find { sec ->
                                sec.address <= sym.value && sym.value < sec.address + sec.size && sec.size > 0
                            }
                            val fileOffset = section?.let { sec ->
                                sym.value - sec.address + sec.offset
                            } ?: sym.value
                            viewModel.navigateToAddress(fileOffset)
                        }
                    })
                }
            }
        }
    }
}

@Composable
private fun SymbolRow(sym: ElfSymbol, onClick: () -> Unit = {}) {
    val bgColor = when {
        sym.isImported -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
        sym.isExported && sym.isFunc -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sym.typeName.take(3),
                style = MaterialTheme.typography.labelSmall,
                color = if (sym.isFunc) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.width(36.dp)
            )
            Text(
                text = sym.bindingName.take(1),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(16.dp)
            )
            Text(
                text = sym.name,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (sym.value != 0L) {
                Text(
                    text = "0x${sym.value.toString(16)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionsTab(state: SoViewerState, viewModel: SoViewerViewModel) {
    val elf = state.elfFile ?: return

    if (elf.sections.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(Res.string.so_no_sections), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        items(elf.sections) { sec ->
            SectionRow(sec, onClick = {
                if (sec.offset > 0 && sec.type != 0) {
                    viewModel.navigateToAddress(sec.offset)
                }
            })
        }
    }
}

@Composable
private fun SectionRow(sec: ElfSection, onClick: () -> Unit = {}) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sec.name.ifEmpty { "(unnamed)" },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = sec.typeName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Offset: 0x${sec.offset.toString(16)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Size: ${sec.size.formatFileSize()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (sec.address != 0L) {
                    Text(
                        text = "Addr: 0x${sec.address.toString(16)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DependenciesTab(state: SoViewerState) {
    val elf = state.elfFile ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (elf.soname != null) {
            SectionHeader("SONAME")
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = elf.soname,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        if (elf.neededLibraries.isNotEmpty()) {
            SectionHeader("Needed Libraries (${elf.neededLibraries.size})")
            elf.neededLibraries.forEach { lib ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = lib,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }

        val relocSyms = elf.dynamicSymbols.filter { it.isImported && it.isFunc }
        if (relocSyms.isNotEmpty()) {
            SectionHeader("Imported Functions (${relocSyms.size})")
            relocSyms.forEach { sym ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = sym.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(1.dp))
            }
        }

        val exportSyms = elf.dynamicSymbols.filter { it.isExported && it.isFunc }
        if (exportSyms.isNotEmpty()) {
            SectionHeader("Exported Functions (${exportSyms.size})")
            exportSyms.forEach { sym ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = sym.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "0x${sym.value.toString(16)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(1.dp))
            }
        }

        if (elf.neededLibraries.isEmpty() && elf.soname == null && relocSyms.isEmpty() && exportSyms.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(Res.string.so_no_dynamic), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 1.dp)) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace
        )
    }
}
