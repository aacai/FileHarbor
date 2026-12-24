package zhiqiu.dbviewer

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.key
import androidx.compose.ui.semantics.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import zhiqiu.applewidgets.kmp.oink.basic.*
import zhiqiu.applewidgets.kmp.oink.overlay.*
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics as M

internal val Document.symbol get() = when {
    busy -> icons.HourglassTop
    pinned -> icons.PushPin
    this is SqlTab -> if (failed) icons.ErrorOutline else icons.Terminal
    this is TableTab -> if (view) icons.Visibility else icons.TableChart
    else -> icons.FolderOpen
}

@Composable
internal fun DocumentStrip(docs: Documents, toggle: () -> Unit, newQuery: () -> Unit,
                           open: () -> Unit, close: (Document) -> Unit, exit: (() -> Unit)?, disconnect: () -> Unit) {
    var more by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth().background(colors.bg)) {
        val compact = maxWidth < DbSizes.compact
        val current = docs.active
        val tabs = if (compact) listOfNotNull(current) else docs.tabs.sortedByDescending { it.pinned }
        Row(Modifier.fillMaxWidth().heightIn(min = if (compact) M.HeightLg else M.HeightMd),
            verticalAlignment = Alignment.CenterVertically) {
            if (exit != null) Action("返回文件", icons.ArrowBack, click = exit)
            if (current != null) Action("对象目录 Ctrl+B", icons.ViewSidebar, click = toggle)
            Row(Modifier.weight(1f).then(if (compact) Modifier else Modifier.horizontalScroll(rememberScrollState()))) {
                if (current == null) OinkText("数据库", Modifier.padding(horizontal = M.Space3), style = styles.label)
                tabs.forEach { tab ->
                    key(tab.id) {
                        TabItem(tab, docs, if (compact) Modifier.weight(1f) else Modifier.widthIn(min = DbSizes.tabMin, max = DbSizes.tabMax).width(IntrinsicSize.Max), close)
                    }
                }
            }
            if (!compact) Action("快速打开 Ctrl+K", icons.Search) { docs.jump = true }
            if (compact) Action("新建 SQL Ctrl+Shift+Q", icons.Add, click = newQuery)
            else OinkButton("SQL", newQuery, variant = OinkButtonVariant.Ghost, leadingIcon = icons.Add,
                modifier = Modifier.semantics { contentDescription = "新建 SQL Ctrl+Shift+Q" })
            if (current != null) Action("全部标签 · ${docs.tabs.size}", icons.List) { docs.listOpen = true }
            Box {
                Action("工作台菜单", icons.MoreHoriz) { more = true }
                OinkMenu(more, { more = false }) {
                    OinkMenuItem("查找对象", { more = false; docs.jump = true }, leadingIcon = icons.Search)
                    if (current != null) {
                        OinkMenuItem("打开 SQL 文件", { more = false; open() }, leadingIcon = icons.FolderOpen)
                        OinkMenuItem(if (current.pinned) "取消固定" else "固定标签",
                            { more = false; current.togglePin() }, leadingIcon = icons.PushPin)
                        OinkMenuItem("关闭当前标签", { more = false; close(current) }, leadingIcon = icons.Close)
                    }
                    OinkMenuItem("断开连接", { more = false; disconnect() }, destructive = true, leadingIcon = icons.PowerSettingsNew)
                }
            }
        }
    }
}

@Composable
private fun TabItem(tab: Document, docs: Documents, modifier: Modifier, close: (Document) -> Unit) {
    val active = docs.active === tab
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val bring = remember { BringIntoViewRequester() }
    val title = docs.label(tab)
    val detail = tab.fullTitle + when {
        tab.busy -> " · 执行中"
        tab.dirty -> if (tab is SqlTab) " · 文本未保存" else " · 记录未提交"
        tab.preview -> " · 预览，再点一次保留"
        else -> ""
    }
    LaunchedEffect(active, tab.pinned, docs.tabs.size, modifier) { if (active) bring.bringIntoView() }
    Box(modifier.bringIntoViewRequester(bring).hoverable(interaction)
        .background(when { active -> colors.surface; hovered -> colors.well; else -> colors.bg })
        .pointerInput(tab.id) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.type == PointerEventType.Press) {
                        if (event.buttons.isSecondaryPressed) menu = true
                        if (event.buttons.isTertiaryPressed) close(tab)
                    }
                }
            }
        }) {
        Row(Modifier.fillMaxWidth().heightIn(min = M.HeightMd), verticalAlignment = Alignment.CenterVertically) {
            OinkTooltip(detail, Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth().heightIn(min = M.HeightMd).onFocusChanged { focused = it.hasFocus }
                    .onPreviewKeyEvent {
                        if (it.key == Key.F10 && it.isShiftPressed && it.type == KeyEventType.KeyDown) {
                            menu = true; true
                        } else false
                    }.clickable { if (active) tab.keep(); docs.focus(tab) }
                    .padding(start = M.Space2), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(M.Space2)) {
                    OinkIcon(tab.symbol, null, size = M.Space4, tint = if (active) colors.accentText else colors.text2)
                    OinkText(title, Modifier.weight(1f, fill = false), color = if (active) colors.text else colors.text2,
                        style = styles.body.copy(fontStyle = if (tab.preview) FontStyle.Italic else FontStyle.Normal),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(Modifier.width(DbSizes.tabIconSlot), contentAlignment = Alignment.Center) {
                when {
                    tab.dirty && !hovered && !focused -> OinkIcon(icons.Circle, detail, size = M.Space2, tint = colors.accentText)
                    hovered || focused || active -> OinkToolbarAction(
                        { if (tab.pinned) tab.togglePin() else close(tab) },
                        if (tab.pinned) "取消固定" else "关闭 ${tab.title}",
                        if (tab.pinned) icons.PushPin else icons.Close, showTooltip = true, minSize = M.HeightSm)
                }
            }
        }
        if (active) Spacer(Modifier.fillMaxWidth().height(M.Hairline * 2).background(colors.accentText))
        Spacer(Modifier.align(Alignment.CenterEnd).height(M.HeightMd).width(M.Hairline).background(colors.line))
        OinkMenu(menu, { menu = false }) {
            if (tab.preview) OinkMenuItem("保留预览", { menu = false; tab.keep() })
            OinkMenuItem(if (tab.pinned) "取消固定" else "固定标签", { menu = false; tab.togglePin() }, leadingIcon = icons.PushPin)
            OinkMenuItem("关闭标签", { menu = false; close(tab) }, leadingIcon = icons.Close)
        }
    }
}
