package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.layout.OinkDivider
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M

private fun Field.numeric() = type.substringBefore('(').lowercase().let {
    it.endsWith("int") || it in listOf("integer", "numeric", "decimal", "real", "double", "double precision", "float")
}

@Composable
internal fun ColumnScope.Grid(page: Page, cards: Boolean, tab: TableTab? = null,
                              selection: CellSelection? = null, sort: ((String) -> Unit)? = null) {
    val fields = page.schema.fields
    val state = tab?.grid ?: selection ?: remember(page) { CellSelection() }
    val horizontal = state.horizontal
    val vertical = state.vertical
    val density = LocalDensity.current
    val clipboard = LocalClipboardManager.current
    val focus = remember { FocusRequester() }
    val widths = fields.map {
        state.widths[it.name] ?: (if (it.key) DbSizes.key else DbSizes.cell) * density.fontScale.coerceIn(1f, 1.6f)
    }
    val numberWidth = M.HeightLg
    val pos = remember(widths, density) {
        with(density) { widths.runningFold(numberWidth.roundToPx()) { sum, width -> sum + width.roundToPx() } }
    }
    fun select(row: Int, column: Int, edit: Boolean = false) {
        if (row !in page.rows.indices || column !in fields.indices) return
        if (tab == null) state.select(row, column)
        else tab.select(row, column, edit = edit)
    }
    fun extend(row: Int, column: Int) {
        if (row in page.rows.indices && column in fields.indices)
            state.rangeEnd = (row to column).takeUnless { row == state.row && column == state.column }
    }
    fun value(row: Int, column: Int): String? {
        val form = tab?.editor
        if (form?.original != null && row == state.row && column in form.draft) return form.draft[column]
        return page.rows[row][column]
    }
    val (cursorRow, cursorColumn) = state.cursor
    val selectedRows = minOf(state.row, cursorRow)..maxOf(state.row, cursorRow)
    val selectedColumns = minOf(state.column, cursorColumn)..maxOf(state.column, cursorColumn)
    fun copy() {
        val text = if (cards || state.rangeEnd == null) value(state.row, state.column) ?: "NULL"
        else selectedRows.joinToString("\n") { row ->
            selectedColumns.joinToString("\t") { column -> tsvCell(value(row, column) ?: "NULL") }
        }
        clipboard.setText(AnnotatedString(text))
    }
    val line = colors.line
    val accent = colors.accentText
    fun Modifier.rowDivider() = drawBehind {
        val thickness = M.Hairline.toPx()
        val y = size.height - thickness / 2
        drawLine(line, Offset(0f, y), Offset(size.width, y), thickness)
    }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(colors.surface).focusRequester(focus).onKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown || tab?.inline != null ||
            state.row !in page.rows.indices || state.column !in fields.indices) return@onKeyEvent false
        val row = if (event.isShiftPressed) cursorRow else state.row
        val column = if (event.isShiftPressed) cursorColumn else state.column
        fun move(toRow: Int, toColumn: Int) {
            if (event.isShiftPressed && !cards) extend(toRow, toColumn) else select(toRow, toColumn)
        }
        when {
            (event.isCtrlPressed || event.isMetaPressed) && event.key == Key.C -> copy()
            event.key == Key.DirectionUp -> move(row - 1, column)
            event.key == Key.DirectionDown -> move(row + 1, column)
            event.key == Key.DirectionLeft -> move(row, column - 1)
            event.key == Key.DirectionRight -> move(row, column + 1)
            event.key == Key.Escape && state.rangeEnd != null -> {
                state.rangeEnd = null
                state.lastVisibleSelection = null
            }
            event.key == Key.F2 || event.key == Key.Enter -> select(state.row, state.column, edit = true)
            else -> return@onKeyEvent false
        }
        true
    }.focusable()) {
        val pinnedColumns = if (!cards && fields.firstOrNull()?.key == true &&
            maxWidth >= DbSizes.compact && numberWidth + widths.first() <= maxWidth / 2) 1 else 0
        val pinnedWidth = pos[pinnedColumns]
        val widthPx = with(density) { maxWidth.roundToPx() }
        // Header and rows share one horizontal scroll and the same visible column boundaries.
        val visibleColumns by remember(pos, pinnedColumns, widthPx, horizontal) {
            derivedStateOf {
                val start = horizontal.value + pinnedWidth
                val end = horizontal.value + widthPx
                val first = (pinnedColumns until fields.size).firstOrNull { pos[it + 1] > start } ?: fields.size
                val after = (first until fields.size).firstOrNull { pos[it] >= end } ?: fields.size
                first until after
            }
        }
        LaunchedEffect(cursorRow, cursorColumn, page, cards, pinnedWidth) {
            if (cursorRow !in page.rows.indices || cursorColumn !in fields.indices) return@LaunchedEffect
            val cell = cursorRow to cursorColumn
            if (state.lastVisibleSelection == cell) return@LaunchedEffect
            state.lastVisibleSelection = cell
            val visible = vertical.layoutInfo.visibleItemsInfo.find { it.index == cursorRow }
            if (visible == null || visible.offset < 0 || visible.offset + visible.size > vertical.layoutInfo.viewportEndOffset)
                vertical.scrollToItem(cursorRow)
            if (!cards && cursorColumn >= pinnedColumns) {
                val left = pos[cursorColumn] - pinnedWidth
                val right = pos[cursorColumn + 1] - widthPx
                if (left < horizontal.value) horizontal.scrollTo(left.coerceAtLeast(0))
                else if (right > horizontal.value) horizontal.scrollTo(right)
            }
        }
        fun Modifier.pinned(isLast: Boolean) = zIndex(1f).absoluteOffset { IntOffset(horizontal.value, 0) }
            .then(if (!isLast) Modifier else Modifier.drawWithContent {
                drawContent()
                if (horizontal.value > 0) {
                    val stroke = M.Hairline.toPx()
                    val x = size.width - stroke / 2
                    drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
                }
            })
        @Composable
        fun columns(cell: @Composable (Int) -> Unit) {
            repeat(pinnedColumns) { cell(it) }
            val first = visibleColumns.first
            val after = visibleColumns.last + 1
            Spacer(Modifier.width(with(density) { (pos[first] - pinnedWidth).toDp() }))
            visibleColumns.forEach { cell(it) }
            Spacer(Modifier.width(with(density) { (pos.last() - pos[after]).toDp() }))
        }
        val gridWidth = with(density) { pos.last().toDp() }.coerceAtLeast(maxWidth)
        val content = if (cards) Modifier else Modifier.horizontalScroll(horizontal).width(gridWidth)
        Column(content.fillMaxSize()) {
            if (!cards) Row(Modifier.fillMaxWidth().background(colors.well).height(IntrinsicSize.Min).rowDivider()) {
                Box(Modifier.width(numberWidth).fillMaxHeight().pinned(isLast = pinnedColumns == 0).background(colors.well).rowDivider(),
                    contentAlignment = Alignment.Center) {
                    OinkText("#", style = styles.caption, color = colors.text2)
                }
                columns { i ->
                    val field = fields[i]
                    Box(Modifier.width(widths[i]).fillMaxHeight().then(
                        if (i < pinnedColumns) Modifier.pinned(isLast = i == pinnedColumns - 1).background(colors.well).rowDivider() else Modifier
                    )) {
                        Row(Modifier.fillMaxWidth().fillMaxHeight()
                            .clickable(enabled = sort != null) { sort?.invoke(field.name) }
                            .heightIn(min = M.HeightMd).padding(M.Space2), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(M.Space1)) {
                            if (field.key) OinkIcon(icons.Key, "定位键", tint = colors.warningText, size = M.Space4)
                            OinkText(field.name, Modifier.weight(1f, fill = false), style = styles.label,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (tab?.request?.sort == field.name)
                                OinkIcon(if (tab.request.desc) icons.ArrowDownward else icons.ArrowUpward, null, tint = accent, size = M.Space4)
                            else if (!field.key && density.fontScale <= 1.25f && field.name.length < 12) OinkText(field.type.substringBefore('(').lowercase().take(9),
                                style = styles.caption, color = colors.text3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        ResizeHandle("调整列宽 ${field.name}",
                            Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(M.Space2),
                            showDivider = false) { delta ->
                            val current = state.widths[field.name] ?: widths[i]
                            state.widths[field.name] = (current + delta).coerceIn(DbSizes.identity, DbSizes.maxCell)
                        }
                    }
                }
            }
            if (page.rows.isEmpty()) {
                val browse = tab?.request
                val filtered = browse != null && (browse.condition != null || browse.search.isNotBlank())
                OinkText(if (filtered) "没有符合条件的记录" else "没有记录",
                    Modifier.padding(M.Space3), style = styles.caption, color = colors.text2)
            }
            LazyColumn(state = vertical, contentPadding = PaddingValues(bottom = M.Space3)) {
                items(page.rows.size) { i ->
                    val selected = state.row == i
                    val rowColor = if (selected) { if (cards) colors.accentSoft else colors.well } else colors.surface
                    if (cards) {
                        Row(Modifier.fillMaxWidth().background(rowColor).clickable { tab?.select(i, 0, show = true) }
                            .padding(M.Space3), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                fields.take(3).forEachIndexed { j, field ->
                                    OinkText("${field.name}   ${value(i, j) ?: "NULL"}", style = if (j == 0) styles.label else styles.body,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            OinkIcon(icons.ChevronRight, "查看记录", tint = colors.text2)
                        }
                        OinkDivider()
                    } else Row(Modifier.fillMaxWidth().background(rowColor).height(IntrinsicSize.Min).rowDivider()) {
                        Box(Modifier.width(numberWidth).fillMaxHeight().pinned(isLast = pinnedColumns == 0).background(rowColor).rowDivider().clickable {
                            focus.requestFocus()
                            select(i, 0)
                        }, contentAlignment = Alignment.Center) {
                            OinkText(((tab?.request?.number ?: 0) * PAGE_SIZE + i + 1).toString(),
                                style = styles.caption, color = if (selected) accent else colors.text2)
                        }
                        columns { j ->
                            val field = fields[j]
                            val text = value(i, j)
                            val current = selected && j == state.column
                            val inline = if (current) tab?.inline else null
                            val changed = selected && tab?.editor?.original != null && tab.editor?.draft?.containsKey(j) == true
                            val inRange = state.rangeEnd != null && i in selectedRows && j in selectedColumns
                            val cell = Modifier.width(widths[j]).fillMaxHeight().heightIn(min = M.ItemHeight)
                                .then(if (j < pinnedColumns) Modifier.pinned(isLast = j == pinnedColumns - 1) else Modifier)
                                .then(when {
                                    j < pinnedColumns -> Modifier.background(if (inRange) colors.accentSoft else rowColor).rowDivider()
                                    inRange -> Modifier.background(colors.accentSoft).rowDivider()
                                    else -> Modifier
                                })
                                .semantics { this.selected = current || inRange }
                                .then(if (current) Modifier.border(M.ControlStroke, accent) else Modifier)
                            if (inline != null && tab != null) {
                                Box(cell.background(colors.surface).padding(horizontal = M.Space2), contentAlignment = Alignment.CenterStart) {
                                    InlineField(inline, { cancel, next ->
                                        if (cancel) tab.inline = null else tab.acceptInput()
                                        focus.requestFocus()
                                        if (next != 0) {
                                            val nextCol = generateSequence(j + next) { it + next }
                                                .takeWhile { it in fields.indices }.firstOrNull { fields[it].editable(false) }
                                            if (nextCol != null) select(i, nextCol, edit = true)
                                        }
                                    })
                                }
                            } else {
                                val numeric = field.numeric()
                                var shiftClick by remember { mutableStateOf(false) }
                                Box(cell.pointerInput(i, j) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            if (event.type == PointerEventType.Press)
                                                shiftClick = event.keyboardModifiers.isShiftPressed
                                        }
                                    }
                                }.combinedClickable(onClick = {
                                    focus.requestFocus()
                                    if (shiftClick) extend(i, j) else select(i, j)
                                    shiftClick = false
                                }, onDoubleClick = {
                                    focus.requestFocus()
                                    if (shiftClick) extend(i, j) else select(i, j, edit = true)
                                    shiftClick = false
                                })
                                    .padding(horizontal = M.Space2, vertical = M.Space1),
                                    contentAlignment = if (numeric) Alignment.CenterEnd else Alignment.CenterStart) {
                                    OinkText((if (changed) "• " else "") + when (text) { null -> "NULL"; "" -> "空串"; else -> text.take(180) },
                                        color = when { changed -> accent; text.isNullOrEmpty() -> colors.text3; else -> colors.text },
                                        style = styles.mono.copy(textAlign = if (numeric) TextAlign.End else TextAlign.Start),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!cards) OinkHorizontalScrollbar(horizontal, Modifier.align(Alignment.BottomCenter))
        OinkVerticalScrollbar(vertical, Modifier.align(Alignment.CenterEnd))
    }
}

private fun tsvCell(value: String): String =
    if (value.any { it == '\t' || it == '\n' || it == '\r' || it == '"' })
        buildString {
            append('"')
            value.forEach { char ->
                if (char == '"') append('"')
                append(char)
            }
            append('"')
        }
    else value

@Composable
private fun InlineField(cell: InlineEdit, finish: (Boolean, Int) -> Unit) {
    val focus = remember(cell) { FocusRequester() }
    var input by remember(cell) { mutableStateOf(TextFieldValue(cell.text, TextRange(0, cell.text.length))) }
    LaunchedEffect(cell) { focus.requestFocus() }
    BasicTextField(input, {
        if (it.text != input.text) { cell.changed = true; cell.text = it.text }
        input = it
    }, Modifier.fillMaxWidth().focusRequester(focus).onPreviewKeyEvent {
        if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (it.key) {
            Key.Escape -> finish(true, 0)
            Key.Enter -> finish(false, 0)
            Key.Tab -> finish(false, if (it.isShiftPressed) -1 else 1)
            else -> return@onPreviewKeyEvent false
        }
        true
    }, singleLine = true, textStyle = styles.mono.copy(color = colors.text), cursorBrush = SolidColor(colors.accentText))
}
