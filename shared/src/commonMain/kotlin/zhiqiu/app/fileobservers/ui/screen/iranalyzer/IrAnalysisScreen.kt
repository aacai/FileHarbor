package zhiqiu.app.fileobservers.ui.screen.iranalyzer
import zhiqiu.applewidgets.kmp.theme.LocalContentColor
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.SaveAlt
import zhiqiu.app.fileobservers.ui.m3.DropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.ExperimentalMaterial3Api
import zhiqiu.app.fileobservers.ui.m3.ExposedDropdownMenu
import zhiqiu.app.fileobservers.ui.m3.ExposedDropdownMenuAnchorType
import zhiqiu.app.fileobservers.ui.m3.ExposedDropdownMenuBox
import zhiqiu.app.fileobservers.ui.m3.menuAnchor
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.IconButton
import zhiqiu.app.fileobservers.ui.m3.PrimaryScrollableTabRow
import zhiqiu.app.fileobservers.ui.m3.Scaffold
import zhiqiu.app.fileobservers.ui.basic.Surface
import zhiqiu.app.fileobservers.ui.m3.Tab
import zhiqiu.app.fileobservers.ui.m3.TopAppBar
import zhiqiu.app.fileobservers.ui.m3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copied_to_clipboard
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.BasicBlock
import zhiqiu.app.fileobservers.core.util.CfgDotExporter
import zhiqiu.app.fileobservers.core.util.IrMethodData
import zhiqiu.app.fileobservers.getDefaultWorkDirPath
import zhiqiu.app.fileobservers.ui.component.MacProgressIndicator
import zhiqiu.app.fileobservers.ui.component.rememberCustomToastState
import zhiqiu.app.fileobservers.ui.screen.iranalyzer.components.CfgView

private fun IrTab.label(): String = when (this) {
    IrTab.CFG -> "CFG"
    IrTab.STATS -> "Stats"
    IrTab.REFERENCES -> "References"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IrAnalysisScreenContent(
    dexPath: String,
    className: String,
    onBack: () -> Unit,
    viewModel: IrAnalysisViewModel = remember { IrAnalysisViewModel() }
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(dexPath, className) {
        viewModel.loadClass(dexPath, className)
    }

    val simpleName = className.removePrefix("L").removeSuffix(";").substringAfterLast('/')
    val packageHint = className
        .removePrefix("L")
        .removeSuffix(";")
        .substringBeforeLast('/', missingDelimiterValue = "")
        .replace('/', '.')

    Scaffold(
        containerColor = OinkTheme.colors.surface,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        BasicText(
                            text = "IR Analysis",
                            style = OinkTheme.textStyles.h4.copy(color = LocalContentColor.current),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            text = if (packageHint.isNotEmpty()) "$packageHint.$simpleName" else simpleName,
                            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OinkTheme.colors.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isLoading) {
                MacProgressIndicator(progress = null, modifier = Modifier.fillMaxWidth())
            }

            state.error?.let { error ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = error,
                        style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)
                    )
                }
            } ?: run {
                state.classData?.let { classData ->
                    MethodSelector(
                        methods = classData.methods,
                        selectedSignature = state.selectedMethodSignature,
                        onMethodSelected = { viewModel.selectMethod(it) }
                    )
                }

                PrimaryScrollableTabRow(
                    selectedTabIndex = state.activeTab.ordinal,
                    edgePadding = 12.dp,
                    containerColor = OinkTheme.colors.surface,
                    divider = {
                        HorizontalDivider(color = OinkTheme.colors.line.copy(alpha = 0.5f))
                    }
                ) {
                    IrTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab
                        Tab(
                            selected = selected,
                            onClick = { viewModel.setActiveTab(tab) },
                            text = {
                                BasicText(
                                    text = tab.label(),
                                    style = OinkTheme.textStyles.label.copy(color = if (selected) {
                                        OinkTheme.colors.accent
                                    } else {
                                        OinkTheme.colors.text2
                                    }, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                                )
                            }
                        )
                    }
                }

                when (state.activeTab) {
                    IrTab.CFG -> CfgTabContent(state, viewModel)
                    IrTab.STATS -> StatsTabContent(state)
                    IrTab.REFERENCES -> ReferencesTabContent(state)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MethodSelector(
    methods: List<IrMethodData>,
    selectedSignature: String?,
    onMethodSelected: (IrMethodData) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedMethod = methods.find { it.methodSignature == selectedSignature }
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = OinkTheme.colors.wellHi.copy(alpha = 0.55f),
            shape = RoundedCornerShape(8.dp)
        ) {
            BasicText(
                text = "${methods.size}",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2, fontWeight = FontWeight.SemiBold)
            )
        }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .clip(shape)
                    .border(1.dp, OinkTheme.colors.line, shape)
                    .background(OinkTheme.colors.bg)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedMethod?.basicBlocks?.isNotEmpty() == true) {
                    Icon(
                        Icons.Default.Insights,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = OinkTheme.colors.accent
                    )
                }
                BasicText(
                    text = selectedMethod?.methodName ?: "Select method",
                    modifier = Modifier.weight(1f),
                    style = OinkTheme.textStyles.body.copy(fontSize = 13.sp, fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = OinkTheme.colors.text2
                )
            }

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                methods.forEach { method ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (method.basicBlocks.isNotEmpty()) {
                                    Icon(
                                        Icons.Default.Insights,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = OinkTheme.colors.accent
                                    )
                                } else {
                                    Spacer(Modifier.size(14.dp))
                                }
                                BasicText(
                                    text = method.methodName,
                                    style = OinkTheme.textStyles.caption.copy(fontSize = 12.sp, fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        onClick = {
                            onMethodSelected(method)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Surface(
        color = OinkTheme.colors.wellHi.copy(alpha = 0.6f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BasicText(
                text = value,
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
            )
            BasicText(
                text = label,
                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
            )
        }
    }
}

@Composable
private fun CfgTabContent(
    state: IrAnalysisState,
    viewModel: IrAnalysisViewModel
) {
    val methodData = state.selectedMethodData
    if (methodData == null || methodData.basicBlocks.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "No method selected or method has no body",
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )
        }
        return
    }

    val clipboard = LocalClipboardManager.current
    val toastState = rememberCustomToastState()
    val scope = rememberCoroutineScope()
    val copiedMsg = stringResource(Res.string.copied_to_clipboard)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricChip(label = "ins", value = "${methodData.totalInstructions}")
            MetricChip(label = "blocks", value = "${methodData.basicBlocks.size}")
            MetricChip(label = "regs", value = "${methodData.registerCount}")
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(CfgDotExporter.toDot(methodData)))
                    toastState.show(copiedMsg)
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copy DOT",
                    modifier = Modifier.size(18.dp),
                    tint = OinkTheme.colors.text2
                )
            }
            IconButton(
                onClick = {
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                val dir = File(getDefaultWorkDirPath())
                                if (!dir.exists()) dir.mkdirs()
                                val out = File(dir, CfgDotExporter.suggestedFileName(methodData))
                                out.writeText(CfgDotExporter.toDot(methodData))
                                out.absolutePath
                            }
                        }
                        result.onSuccess { path ->
                            toastState.show("Saved DOT: $path")
                        }.onFailure { e ->
                            toastState.show(e.message ?: "Save DOT failed")
                        }
                    }
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.SaveAlt,
                    contentDescription = "Export DOT",
                    modifier = Modifier.size(18.dp),
                    tint = OinkTheme.colors.text2
                )
            }
        }

        CfgView(
            blocks = methodData.basicBlocks,
            edges = methodData.edges,
            selectedBlockId = state.selectedBlockId,
            onBlockClick = { viewModel.selectBlock(it) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    1.dp,
                    OinkTheme.colors.line.copy(alpha = 0.6f),
                    RoundedCornerShape(12.dp)
                )
        )

        state.selectedBlockId?.let { blockId ->
            val block = methodData.basicBlocks.find { it.id == blockId }
            if (block != null) {
                BlockDetailPanel(block = block, modifier = Modifier.padding(8.dp))
            }
        }
    }
}

@Composable
private fun BlockDetailPanel(block: BasicBlock, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = OinkTheme.colors.surface,
        shape = shape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BasicText(
                    text = "BB${block.id}",
                    style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.accent, fontWeight = FontWeight.SemiBold)
                )
                BasicText(
                    text = "0x${block.startOffset.toString(16)} – 0x${block.endOffset.toString(16)}",
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2, fontFamily = FontFamily.Monospace)
                )
                Spacer(Modifier.weight(1f))
                BasicText(
                    text = "${block.instructions.size} ops",
                    style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2)
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(OinkTheme.colors.bg)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val muted = OinkTheme.colors.text2
                val ink = OinkTheme.colors.text
                block.instructions.forEach { inst ->
                    BasicText(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = muted)) {
                                append("0x")
                                append(inst.offset.toString(16).padStart(4, '0'))
                                append("  ")
                            }
                            withStyle(SpanStyle(color = ink, fontWeight = FontWeight.Medium)) {
                                append(inst.opcode)
                            }
                            if (inst.registers.isNotBlank()) {
                                withStyle(SpanStyle(color = ink)) {
                                    append(' ')
                                    append(inst.registers)
                                }
                            }
                            if (inst.extra.isNotBlank()) {
                                withStyle(SpanStyle(color = muted)) {
                                    append(' ')
                                    append(inst.extra)
                                }
                            }
                        },
                        style = OinkTheme.textStyles.caption.copy(fontSize = 11.sp, fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsTabContent(state: IrAnalysisState) {
    val methodData = state.selectedMethodData
    if (methodData == null || methodData.instructionStats.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "No data",
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )
        }
        return
    }

    val stats = methodData.instructionStats
    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(stats) {
        modelProducer.runTransaction {
            columnModel { series(y = stats.values.toList()) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        BasicText(
            text = "Instruction Distribution",
            modifier = Modifier.padding(bottom = 4.dp),
            style = OinkTheme.textStyles.h4.copy(fontWeight = FontWeight.SemiBold).copy(color = LocalContentColor.current)
        )

        BasicText(
            text = "${methodData.totalInstructions} instructions · ${methodData.basicBlocks.size} basic blocks",
            modifier = Modifier.padding(bottom = 16.dp),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )

        val categories = stats.keys.toList()
        Surface(
            color = OinkTheme.colors.bg,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberColumnCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        itemPlacer = HorizontalAxis.ItemPlacer.segmented(),
                        valueFormatter = CartesianValueFormatter { _, value, _ ->
                            val idx = value.toInt()
                            if (idx in categories.indices) categories[idx] else ""
                        }
                    )
                ),
                modelProducer = modelProducer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .padding(12.dp),
                scrollState = rememberVicoScrollState(),
                zoomState = rememberVicoZoomState()
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        BasicText(
            text = "Breakdown",
            modifier = Modifier.padding(bottom = 8.dp),
            style = OinkTheme.textStyles.label.copy(fontWeight = FontWeight.SemiBold).copy(color = LocalContentColor.current)
        )

        stats.forEach { (category, count) ->
            val percentage = if (methodData.totalInstructions > 0) {
                count * 100f / methodData.totalInstructions
            } else 0f

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(OinkTheme.colors.bg)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = category,
                    style = OinkTheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
                )
                BasicText(
                    text = "$count  ·  ${"%.1f".format(percentage)}%",
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                )
            }
        }
    }
}

@Composable
private fun ReferencesTabContent(state: IrAnalysisState) {
    val classData = state.classData
    if (classData == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "No data",
                style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Class Info") {
                InfoRow("Name", classData.className)
                classData.superClass?.let { InfoRow("Super", it) }
                if (classData.interfaces.isNotEmpty()) {
                    InfoRow("Interfaces", classData.interfaces.joinToString(", "))
                }
            }
        }

        if (classData.fieldReferences.isNotEmpty()) {
            item {
                SectionCard(title = "Field References (${classData.fieldReferences.size})") {
                    classData.fieldReferences.forEach { ReferenceItem(it) }
                }
            }
        }

        if (classData.methodReferences.isNotEmpty()) {
            item {
                SectionCard(title = "Method References (${classData.methodReferences.size})") {
                    classData.methodReferences.forEach { ReferenceItem(it) }
                }
            }
        }

        if (classData.stringReferences.isNotEmpty()) {
            item {
                SectionCard(title = "String References (${classData.stringReferences.size})") {
                    classData.stringReferences.forEach { ReferenceItem(it) }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        color = OinkTheme.colors.bg,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            BasicText(
                text = title,
                modifier = Modifier.padding(bottom = 8.dp),
                style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.accent, fontWeight = FontWeight.SemiBold)
            )
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        BasicText(
            text = "$label: ",
            modifier = Modifier.width(72.dp),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
        )
        BasicText(
            text = value,
            style = OinkTheme.textStyles.caption.copy(fontFamily = FontFamily.Monospace).copy(color = LocalContentColor.current)
        )
    }
}

@Composable
private fun ReferenceItem(text: String) {
    BasicText(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(OinkTheme.colors.wellHi.copy(alpha = 0.45f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    )
}
