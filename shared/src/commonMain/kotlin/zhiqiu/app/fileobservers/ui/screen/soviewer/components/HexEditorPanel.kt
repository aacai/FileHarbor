package zhiqiu.app.fileobservers.ui.screen.soviewer.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.Surface
import zhiqiu.app.fileobservers.ui.m3.Text
import zhiqiu.app.fileobservers.ui.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.so_go
import fileobserverskm.shared.generated.resources.so_go_to_addr
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.component.LazyColumnScrollbar
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import zhiqiu.app.fileobservers.ui.screen.soviewer.HexRow
import zhiqiu.app.fileobservers.ui.screen.soviewer.SoViewerState
import zhiqiu.app.fileobservers.ui.screen.soviewer.SoViewerViewModel

private val AddrColWidth = 72.dp
private val ByteCellWidth = 30.dp
private val ByteCellHeight = 30.dp
private val AsciiColWidth = 128.dp
private val HexFontSize = 12.sp

/** 一整行 hex 内容的最小宽度（地址 + 16 字节 + ASCII） */
private val HexContentWidth =
    AddrColWidth + 4.dp + ByteCellWidth * 16 + 6.dp + 8.dp + AsciiColWidth + 8.dp

@Composable
fun HexEditorPanel(
    state: SoViewerState,
    viewModel: SoViewerViewModel,
) {
    val listState = rememberLazyListState()
    val hScroll = rememberScrollState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.hexScrollTo) {
        state.hexScrollTo?.let { targetAddr ->
            val rowIndex =
                state.hexRows.indexOfFirst {
                    targetAddr in it.address until (it.address + it.bytes.size)
                }
            if (rowIndex >= 0) {
                listState.animateScrollToItem(rowIndex)
            }
            viewModel.clearHexScrollTo()
        }
    }

    LaunchedEffect(state.hasMoreHex) {
        if (!state.hasMoreHex) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (total == 0) -1 else total - lastVisible
        }
            .distinctUntilChanged()
            .filter { remaining -> remaining in 0..8 }
            .collect { viewModel.loadMoreHex() }
    }

    LaunchedEffect(state.selectedAddress) {
        if (state.selectedAddress >= 0) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .imePadding()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    handleHexKeyEvent(event.key, viewModel)
                },
    ) {
        HexToolbar(state = state, viewModel = viewModel)

        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalScroll(hScroll),
        ) {
            Column(modifier = Modifier.width(HexContentWidth).fillMaxHeight()) {
                HexColumnHeader()
                LazyColumnScrollbar(
                    listState = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 8.dp),
                    ) {
                        items(state.hexRows, key = { it.address }) { row ->
                            HexEditorRow(
                                row = row,
                                selectedAddress = state.selectedAddress,
                                displayHex = { addr -> viewModel.displayHexForAddress(addr) },
                                onSelectAddress = { viewModel.selectAddress(it) },
                            )
                        }
                        if (state.isLoadingMoreHex) {
                            item {
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    MacProgressIndicator(
                                        progress = null,
                                        modifier = Modifier.width(120.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.selectedAddress >= 0) {
            HexKeypad(
                onDigit = { viewModel.typeHexDigit(it) },
                onBackspace = { viewModel.backspaceNibble() },
                onMove = { viewModel.moveSelection(it) },
                onClose = { viewModel.clearSelection() },
            )
        }
    }
}

@Composable
private fun HexToolbar(
    state: SoViewerState,
    viewModel: SoViewerViewModel,
) {
    var jumpAddr by remember { mutableStateOf("") }
    val selected = state.selectedAddress
    val statusText =
        remember(selected, state.pendingNibble, state.hexRows, state.patchCount) {
            if (selected < 0) {
                "点选字节开始编辑"
            } else {
                val orig = viewModel.originalByteAt(selected)
                val cur = viewModel.currentByteAt(selected)
                val pending = state.pendingNibble
                val addr = "0x${selected.toString(16).uppercase()}"
                when {
                    pending != null -> "$addr · ${pending}_"
                    orig != null && cur != null && orig != cur ->
                        "$addr · ${fmt(orig)}→${fmt(cur)}"
                    cur != null -> "$addr · ${fmt(cur)}"
                    else -> addr
                }
            }
        }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = jumpAddr,
                onValueChange = {
                    jumpAddr = it.filter { c -> c.isDigit() || c in 'a'..'f' || c in 'A'..'F' }
                },
                placeholder = {
                    Text(
                        stringResource(Res.string.so_go_to_addr),
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                },
                singleLine = true,
                modifier = Modifier.width(148.dp).height(48.dp),
                textStyle =
                    MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                shape = RoundedCornerShape(10.dp),
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                keyboardActions =
                    KeyboardActions(
                        onGo = {
                            jumpAddr.trim().toLongOrNull(16)?.let { viewModel.navigateToAddress(it) }
                        },
                    ),
            )
            TextButton(
                onClick = {
                    jumpAddr.trim().toLongOrNull(16)?.let { viewModel.navigateToAddress(it) }
                },
            ) {
                Text(stringResource(Res.string.so_go), fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun HexColumnHeader() {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier =
                Modifier
                    .width(HexContentWidth)
                    .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Offset",
                modifier = Modifier.width(AddrColWidth),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                color = muted,
                fontSize = 11.sp,
            )
            Spacer(modifier = Modifier.width(4.dp))
            for (i in 0 until SoViewerViewModel.HEX_ROW_BYTES) {
                Text(
                    text = String.format("%02X", i),
                    modifier = Modifier.width(ByteCellWidth),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = muted,
                    fontSize = 10.sp,
                )
                if (i == 7) Spacer(modifier = Modifier.width(6.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ASCII",
                modifier = Modifier.width(AsciiColWidth),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                color = muted,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun HexEditorRow(
    row: HexRow,
    selectedAddress: Long,
    displayHex: (Long) -> String,
    onSelectAddress: (Long) -> Unit,
) {
    val addrColor = MaterialTheme.colorScheme.onSurfaceVariant
    val byteColor = MaterialTheme.colorScheme.onSurface
    val modifiedColor = MaterialTheme.colorScheme.error
    val selectedBg = MaterialTheme.colorScheme.primaryContainer
    val selectedFg = MaterialTheme.colorScheme.onPrimaryContainer

    Row(
        modifier =
            Modifier
                .width(HexContentWidth)
                .padding(horizontal = 4.dp, vertical = 1.dp)
                .height(ByteCellHeight + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = String.format("%08X", row.address),
            modifier = Modifier.width(AddrColWidth),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = addrColor,
            fontSize = HexFontSize,
        )
        Spacer(modifier = Modifier.width(4.dp))

        for (i in row.bytes.indices) {
            val addr = row.address + i
            val isSelected = addr == selectedAddress
            val isModified = row.modified.getOrElse(i) { false }
            val label = displayHex(addr)

            Box(
                modifier =
                    Modifier
                        .width(ByteCellWidth)
                        .height(ByteCellHeight)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isSelected) selectedBg else Color.Transparent)
                        .clickable { onSelectAddress(addr) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (isSelected || isModified) FontWeight.Bold else FontWeight.Normal,
                    color =
                        when {
                            isSelected -> selectedFg
                            isModified -> modifiedColor
                            else -> byteColor
                        },
                    fontSize = HexFontSize,
                    maxLines = 1,
                )
            }
            if (i == 7) Spacer(modifier = Modifier.width(6.dp))
        }

        if (row.bytes.size < SoViewerViewModel.HEX_ROW_BYTES) {
            val pad = SoViewerViewModel.HEX_ROW_BYTES - row.bytes.size
            repeat(pad) { i ->
                Spacer(modifier = Modifier.width(ByteCellWidth))
                if (row.bytes.size + i == 7) Spacer(modifier = Modifier.width(6.dp))
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(modifier = Modifier.width(AsciiColWidth)) {
            for (i in row.bytes.indices) {
                val addr = row.address + i
                val isSelected = addr == selectedAddress
                val isModified = row.modified.getOrElse(i) { false }
                val b = row.bytes[i]
                val c = if (b in 0x20..0x7e) b.toInt().toChar() else '.'
                Text(
                    text = c.toString(),
                    modifier =
                        Modifier
                            .width(8.dp)
                            .background(if (isSelected) selectedBg else Color.Transparent)
                            .clickable { onSelectAddress(addr) },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color =
                        when {
                            isSelected -> selectedFg
                            isModified -> modifiedColor
                            else -> addrColor
                        },
                    fontSize = HexFontSize,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun HexKeypad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onMove: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val digits =
        listOf(
            listOf('0', '1', '2', '3'),
            listOf('4', '5', '6', '7'),
            listOf('8', '9', 'A', 'B'),
            listOf('C', 'D', 'E', 'F'),
        )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            digits.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { ch ->
                        HexKey(
                            label = ch.toString(),
                            modifier = Modifier.weight(1f),
                            emphasized = true,
                            onClick = { onDigit(ch) },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HexKey(label = "←", modifier = Modifier.weight(1f), onClick = { onMove(-1) })
                HexKey(label = "→", modifier = Modifier.weight(1f), onClick = { onMove(1) })
                HexKey(label = "⌫", modifier = Modifier.weight(1f), onClick = onBackspace)
                HexKey(
                    label = "关闭",
                    modifier = Modifier.weight(1f),
                    emphasized = false,
                    onClick = onClose,
                )
            }
        }
    }
}

@Composable
private fun HexKey(
    label: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(12.dp),
        color =
            if (emphasized) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        tonalElevation = if (emphasized) 0.dp else 1.dp,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color =
                    if (emphasized) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
            )
        }
    }
}

private fun fmt(b: Byte): String = String.format("%02X", b.toInt() and 0xFF)

private fun handleHexKeyEvent(
    key: Key,
    viewModel: SoViewerViewModel,
): Boolean =
    when (key) {
        Key.DirectionLeft -> {
            viewModel.moveSelection(-1)
            true
        }
        Key.DirectionRight -> {
            viewModel.moveSelection(1)
            true
        }
        Key.DirectionUp -> {
            viewModel.moveSelection(-SoViewerViewModel.HEX_ROW_BYTES)
            true
        }
        Key.DirectionDown -> {
            viewModel.moveSelection(SoViewerViewModel.HEX_ROW_BYTES)
            true
        }
        Key.Backspace, Key.Delete -> {
            viewModel.backspaceNibble()
            true
        }
        Key.Escape -> {
            viewModel.clearSelection()
            true
        }
        else -> {
            val ch = keyToHexChar(key) ?: return false
            viewModel.typeHexDigit(ch)
            true
        }
    }

private fun keyToHexChar(key: Key): Char? =
    when (key) {
        Key.Zero, Key.NumPad0 -> '0'
        Key.One, Key.NumPad1 -> '1'
        Key.Two, Key.NumPad2 -> '2'
        Key.Three, Key.NumPad3 -> '3'
        Key.Four, Key.NumPad4 -> '4'
        Key.Five, Key.NumPad5 -> '5'
        Key.Six, Key.NumPad6 -> '6'
        Key.Seven, Key.NumPad7 -> '7'
        Key.Eight, Key.NumPad8 -> '8'
        Key.Nine, Key.NumPad9 -> '9'
        Key.A -> 'A'
        Key.B -> 'B'
        Key.C -> 'C'
        Key.D -> 'D'
        Key.E -> 'E'
        Key.F -> 'F'
        else -> null
    }
