package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.cfg_obfuscate_action
import fileobserverskm.shared.generated.resources.cfg_obfuscate_depth_heavy
import fileobserverskm.shared.generated.resources.cfg_obfuscate_depth_heavy_desc
import fileobserverskm.shared.generated.resources.cfg_obfuscate_depth_label
import fileobserverskm.shared.generated.resources.cfg_obfuscate_depth_light
import fileobserverskm.shared.generated.resources.cfg_obfuscate_depth_light_desc
import fileobserverskm.shared.generated.resources.cfg_obfuscate_depth_medium
import fileobserverskm.shared.generated.resources.cfg_obfuscate_depth_medium_desc
import fileobserverskm.shared.generated.resources.cfg_obfuscate_kept_count
import fileobserverskm.shared.generated.resources.cfg_obfuscate_no_classes
import fileobserverskm.shared.generated.resources.cfg_obfuscate_proguard_rules
import fileobserverskm.shared.generated.resources.cfg_obfuscate_reset_rules
import fileobserverskm.shared.generated.resources.cfg_obfuscate_rules_count
import fileobserverskm.shared.generated.resources.cfg_obfuscate_rules_hint
import fileobserverskm.shared.generated.resources.cfg_obfuscate_rules_placeholder
import fileobserverskm.shared.generated.resources.cfg_obfuscate_search_hint
import fileobserverskm.shared.generated.resources.cfg_obfuscate_select_classes
import fileobserverskm.shared.generated.resources.cfg_obfuscate_selected_count
import fileobserverskm.shared.generated.resources.cfg_obfuscate_title
import fileobserverskm.shared.generated.resources.deselect_all
import fileobserverskm.shared.generated.resources.loading
import fileobserverskm.shared.generated.resources.select_all
import zhiqiu.app.fileobservers.core.archive.ArchiveManager
import zhiqiu.app.fileobservers.core.util.ControlFlowObfuscator
import zhiqiu.app.fileobservers.core.util.DexClassInfo
import zhiqiu.app.fileobservers.core.util.DexPackageNode
import zhiqiu.app.fileobservers.core.util.DexParser
import zhiqiu.app.fileobservers.core.util.ObfuscateConfig
import zhiqiu.app.fileobservers.core.util.ObfuscateDepth
import zhiqiu.app.fileobservers.core.util.ObfuscateResult
import zhiqiu.app.fileobservers.core.util.ObfuscationDebugInfo
import zhiqiu.app.fileobservers.core.util.ObfuscationPhase
import zhiqiu.app.fileobservers.core.util.ObfuscationProgress
import zhiqiu.app.fileobservers.core.util.ProGuardRule
import zhiqiu.app.fileobservers.core.util.ProGuardRulesParser
import zhiqiu.app.fileobservers.core.util.RuleMatchInfo
import zhiqiu.app.fileobservers.core.util.RuleType
import zhiqiu.app.fileobservers.currentTimeMillis
import zhiqiu.app.fileobservers.getTempDir
import java.io.File

data class ControlFlowObfuscateScreen(
    val dexFiles: List<String>,
    val apkPath: String? = null
) : Screen {

    override val key = uniqueScreenKey

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()

        var depth by remember { mutableStateOf(ObfuscateDepth.MEDIUM) }
        var selectedClasses by remember { mutableStateOf<Set<String>>(emptySet()) }
        var selectedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }
        var packageTree by remember { mutableStateOf<DexPackageNode?>(null) }
        var isLoadingClasses by remember { mutableStateOf(true) }
        var loadingMessage by remember { mutableStateOf("") }
        var resolvedDexFiles by remember { mutableStateOf(dexFiles) }
        var searchQuery by remember { mutableStateOf("") }
        var expandedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }

        var proGuardText by remember { mutableStateOf(ProGuardRulesParser.DEFAULT_RULES) }
        var showRulesEditor by remember { mutableStateOf(false) }
        var debugMode by remember { mutableStateOf(true) }
        var enableKeepRules by remember { mutableStateOf(true) }

        var isObfuscating by remember { mutableStateOf(false) }
        var obfuscationProgress by remember { mutableStateOf<ObfuscationProgress?>(null) }
        var obfuscationJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

        LaunchedEffect(dexFiles, apkPath) {
            isLoadingClasses = true
            packageTree = null
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val filesToParse = if (apkPath != null) {
                        withContext(Dispatchers.Main) { loadingMessage = "Extracting DEX from APK..." }
                        val apkFile = File(apkPath)
                        val tempDir = File(getTempDir(), "dex_preview_${currentTimeMillis()}")
                        tempDir.mkdirs()
                        runCatching {
                            ArchiveManager.listZipEntries(apkFile).forEach { entry ->
                                if (!entry.isDirectory && entry.name.lowercase().endsWith(".dex")) {
                                    runCatching {
                                        ArchiveManager.extractSingleEntry(
                                            archiveFile = apkFile,
                                            entryPath = entry.path,
                                            outputFile = File(tempDir, entry.name)
                                        )
                                    }
                                }
                            }
                        }
                        val extracted = DexParser.findDexFilesInDirectory(tempDir.absolutePath)
                        withContext(Dispatchers.Main) { resolvedDexFiles = extracted.map { it.absolutePath } }
                        extracted
                    } else {
                        withContext(Dispatchers.Main) { loadingMessage = "Parsing DEX files..." }
                        dexFiles.map { File(it) }
                    }
                    withContext(Dispatchers.Main) { loadingMessage = "Parsing classes..." }
                    val classes = DexParser.parse(filesToParse) {}
                    DexParser.buildPackageTree(classes)
                }
            }
            result.onSuccess { tree ->
                packageTree = tree
                isLoadingClasses = false
            }.onFailure {
                isLoadingClasses = false
            }
        }

        val parsedRules by remember(proGuardText) {
            derivedStateOf { ProGuardRulesParser.parse(proGuardText) }
        }

        val keptClassNames by remember(parsedRules, packageTree) {
            derivedStateOf {
                if (packageTree == null) emptySet()
                else collectKeptClassNames(packageTree!!, parsedRules)
            }
        }

        val flatItems = remember(packageTree, expandedPaths, searchQuery) {
            if (packageTree == null) emptyList()
            else buildFlatList(packageTree!!, expandedPaths, searchQuery)
        }

        val totalSelected = remember(selectedClasses, selectedPackages, packageTree) {
            val classCount = selectedClasses.size
            val packageClassCount = selectedPackages.sumOf { pkg ->
                val node = packageTree?.let { findPackageNode(it, pkg) }
                node?.let { countAllClassesInPackage(it) } ?: 0
            }
            classCount + packageClassCount
        }

        fun isPathCoveredBySelectedPackage(path: String): Boolean {
            for (pkg in selectedPackages) {
                if (path == pkg || path.startsWith("$pkg.")) return true
            }
            return false
        }

        fun isClassCoveredBySelectedPackage(fullName: String): Boolean {
            val dotName = fullName.removePrefix("L").removeSuffix(";").replace('/', '.')
            val lastDot = dotName.lastIndexOf('.')
            if (lastDot == -1) return false
            val pkg = dotName.substring(0, lastDot)
            return isPathCoveredBySelectedPackage(pkg)
        }

        fun doObfuscate() {
            val config = ObfuscateConfig(
                depth = depth,
                targetClasses = selectedClasses,
                targetPackages = selectedPackages,
                keepRules = if (enableKeepRules) parsedRules else emptyList(),
                debugMode = debugMode,
                enableKeepRules = enableKeepRules
            )
            isObfuscating = true
            val currentApkPath = apkPath
            obfuscationJob = scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val files = resolvedDexFiles.map { File(it) }
                        val outputFiles = files.map { dexFile ->
                            val outputName = dexFile.nameWithoutExtension + "-obfuscated.dex"
                            File(dexFile.parent, outputName)
                        }
                        val results = ControlFlowObfuscator.obfuscateDexFiles(
                            dexFiles = files,
                            outputFiles = outputFiles,
                            config = config
                        ) { progress ->
                            obfuscationProgress = progress
                        }

                        if (currentApkPath != null) {
                            obfuscationProgress = ObfuscationProgress(
                                phase = ObfuscationPhase.ASSEMBLING_DEX,
                                dexName = "APK",
                                message = "Rebuilding APK..."
                            )
                            val apkFile = File(currentApkPath)
                            val outputApk = File(
                                apkFile.parent,
                                "${apkFile.nameWithoutExtension}-obfuscated.apk"
                            )
                            val dexReplacements = mutableMapOf<String, File>()
                            for (i in files.indices) {
                                val originalName = files[i].name
                                val obfuscatedFile = outputFiles[i]
                                if (obfuscatedFile.exists()) {
                                    dexReplacements[originalName] = obfuscatedFile
                                }
                            }
                            ArchiveManager.replaceDexInApk(apkFile, outputApk, dexReplacements)
                        }

                        results
                    }
                }
                isObfuscating = false
                obfuscationProgress = null
                obfuscationJob = null
                result.onSuccess { results ->
                    val mergedDebugInfo = if (results.any { it.debugInfo != null }) {
                        ObfuscationDebugInfo(
                            obfuscatedClasses = results.flatMap { it.debugInfo?.obfuscatedClasses ?: emptyList() }.sorted(),
                            skippedClasses = results.flatMap { it.debugInfo?.skippedClasses ?: emptyList() }.sortedBy { it.className },
                            keptClasses = results.flatMap { it.debugInfo?.keptClasses ?: emptyList() }.sorted(),
                            ruleMatches = results.flatMap { it.debugInfo?.ruleMatches ?: emptyList() }
                                .groupBy { it.rule }
                                .map { (rule, matches) ->
                                    RuleMatchInfo(
                                        rule,
                                        matches.flatMap { it.matchedClasses }.sorted()
                                    )
                                },
                            skippedMethods = results.flatMap { it.debugInfo?.skippedMethods ?: emptyList() },
                            obfuscatedMethods = results.flatMap { it.debugInfo?.obfuscatedMethods ?: emptyList() },
                            keptMethods = results.flatMap { it.debugInfo?.keptMethods ?: emptyList() }
                        )
                    } else null
                    val merged = ObfuscateResult(
                        totalMethods = results.sumOf { it.totalMethods },
                        obfuscatedMethods = results.sumOf { it.obfuscatedMethods },
                        skippedMethods = results.sumOf { it.skippedMethods },
                        targetMethods = results.sumOf { it.targetMethods },
                        keptMethods = results.sumOf { it.keptMethods },
                        errors = results.flatMap { it.errors },
                        debugInfo = mergedDebugInfo
                    )
                    navigator.push(ControlFlowObfuscateResultScreen(result = merged))
                }.onFailure {
                    // Show error via snackbar or navigate back
                    navigator.pop()
                }
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(Res.string.cfg_obfuscate_title)) },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null
                            )
                        }
                    }
                )
            },
            bottomBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { navigator.pop() }) {
                        Text(stringResource(Res.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { doObfuscate() },
                        enabled = !isObfuscating
                    ) {
                        Text(stringResource(Res.string.cfg_obfuscate_action))
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.cfg_obfuscate_depth_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                // 混淆强度选择卡片
                ObfuscateDepth.entries.forEach { d ->
                    val isSelected = depth == d
                    val (intensityColor, intensityLevel) = when (d) {
                        ObfuscateDepth.LIGHT -> MaterialTheme.colorScheme.tertiary to 0.3f
                        ObfuscateDepth.MEDIUM -> MaterialTheme.colorScheme.secondary to 0.6f
                        ObfuscateDepth.HEAVY -> MaterialTheme.colorScheme.error to 1.0f
                    }
                    val (title, desc) = when (d) {
                        ObfuscateDepth.LIGHT -> stringResource(Res.string.cfg_obfuscate_depth_light) to stringResource(Res.string.cfg_obfuscate_depth_light_desc)
                        ObfuscateDepth.MEDIUM -> stringResource(Res.string.cfg_obfuscate_depth_medium) to stringResource(Res.string.cfg_obfuscate_depth_medium_desc)
                        ObfuscateDepth.HEAVY -> stringResource(Res.string.cfg_obfuscate_depth_heavy) to stringResource(Res.string.cfg_obfuscate_depth_heavy_desc)
                    }

                    Surface(
                        onClick = { depth = d },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) intensityColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) intensityColor else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // 强度指示器圆点
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(
                                                color = intensityColor.copy(alpha = intensityLevel),
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSelected) intensityColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = intensityColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            // 强度进度条
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { intensityLevel },
                                modifier = Modifier.fillMaxWidth(),
                                color = intensityColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = enableKeepRules,
                        onCheckedChange = { enableKeepRules = it }
                    )
                    Text(
                        text = "启用 ProGuard 规则",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Checkbox(
                        checked = debugMode,
                        onCheckedChange = { debugMode = it }
                    )
                    Text(
                        text = "调试模式",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.cfg_obfuscate_select_classes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (keptClassNames.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = stringResource(Res.string.cfg_obfuscate_kept_count, keptClassNames.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(Res.string.cfg_obfuscate_selected_count, totalSelected),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (totalSelected > 0) {
                                    selectedClasses = emptySet()
                                    selectedPackages = emptySet()
                                } else {
                                    val allPackages = mutableListOf<String>()
                                    packageTree?.let { collectAllPackagePaths(it, "", allPackages) }
                                    selectedPackages = allPackages.toSet()
                                }
                            }
                        ) {
                            Text(
                                text = if (totalSelected > 0) stringResource(Res.string.deselect_all)
                                else stringResource(Res.string.select_all),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.cfg_obfuscate_search_hint),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (isLoadingClasses) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = loadingMessage.ifBlank { stringResource(Res.string.loading) },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else if (flatItems.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(stringResource(Res.string.cfg_obfuscate_no_classes), style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    val classListScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .heightIn(max = 400.dp)
                            .verticalScroll(classListScrollState)
                    ) {
                        flatItems.forEach { item ->
                            when (item) {
                                is FlatTreeItem.PackageNode -> PackageRow(
                                    node = item.node,
                                    depth = item.depth,
                                    childCount = item.childCount,
                                    expanded = item.path in expandedPaths,
                                    displayName = item.displayName,
                                    isPackageSelected = item.path in selectedPackages || isPathCoveredBySelectedPackage(item.path),
                                    keptCount = countKeptInPackage(item.node, keptClassNames),
                                    onToggle = {
                                        val current = expandedPaths
                                        expandedPaths = if (item.path in current) current - item.path
                                        else current + item.path
                                    },
                                    onSelectionToggle = { checked ->
                                        if (checked) {
                                            selectedPackages = selectedPackages + item.path
                                            selectedClasses = selectedClasses - collectClassNamesInPackage(item.node)
                                        } else {
                                            val parentPkgs = selectedPackages.filter { item.path.startsWith("$it.") }
                                            selectedPackages = selectedPackages - item.path - parentPkgs.toSet()
                                        }
                                    }
                                )
                                is FlatTreeItem.ClassNode -> ClassRow(
                                    cls = item.info,
                                    depth = item.depth,
                                    isKept = item.info.fullName in keptClassNames,
                                    isSelected = item.info.fullName in selectedClasses || isClassCoveredBySelectedPackage(item.info.fullName),
                                    onSelectionToggle = { checked ->
                                        if (checked) {
                                            selectedClasses = selectedClasses + item.info.fullName
                                        } else {
                                            val dotName = item.info.fullName.removePrefix("L").removeSuffix(";").replace('/', '.')
                                            val lastDot = dotName.lastIndexOf('.')
                                            if (lastDot > 0) {
                                                val parentPkg = dotName.substring(0, lastDot)
                                                if (parentPkg in selectedPackages) {
                                                    val pkgNode = findPackageNode(packageTree!!, parentPkg)
                                                    if (pkgNode != null) {
                                                        selectedPackages = selectedPackages - parentPkg
                                                        selectedClasses = selectedClasses + collectClassNamesInPackage(pkgNode) - item.info.fullName
                                                    } else {
                                                        selectedClasses = selectedClasses - item.info.fullName
                                                    }
                                                } else {
                                                    selectedClasses = selectedClasses - item.info.fullName
                                                }
                                            } else {
                                                selectedClasses = selectedClasses - item.info.fullName
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showRulesEditor = !showRulesEditor }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(Res.string.cfg_obfuscate_proguard_rules),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.cfg_obfuscate_rules_count, parsedRules.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = { proGuardText = ProGuardRulesParser.DEFAULT_RULES }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(Res.string.cfg_obfuscate_reset_rules),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showRulesEditor,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = proGuardText,
                            onValueChange = { proGuardText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            placeholder = {
                                Text(
                                    text = stringResource(Res.string.cfg_obfuscate_rules_placeholder),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(Res.string.cfg_obfuscate_rules_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (isObfuscating && obfuscationProgress != null) {
            ObfuscationProgressDialog(
                progress = obfuscationProgress!!,
                onCancel = {
                    obfuscationJob?.cancel()
                    obfuscationJob = null
                    isObfuscating = false
                    obfuscationProgress = null
                }
            )
        }
    }
}