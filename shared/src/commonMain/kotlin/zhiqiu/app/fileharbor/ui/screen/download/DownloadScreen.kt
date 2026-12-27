package zhiqiu.app.fileharbor.ui.screen.download

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.download_center_bad_url
import fileharbor.shared.generated.resources.download_center_badge_m3u8
import fileharbor.shared.generated.resources.download_center_badge_threads
import fileharbor.shared.generated.resources.download_center_cancel
import fileharbor.shared.generated.resources.download_center_created
import fileharbor.shared.generated.resources.download_center_empty_url
import fileharbor.shared.generated.resources.download_center_hint
import fileharbor.shared.generated.resources.download_center_not_ready
import fileharbor.shared.generated.resources.download_center_pause
import fileharbor.shared.generated.resources.download_center_progress
import fileharbor.shared.generated.resources.download_center_refresh
import fileharbor.shared.generated.resources.download_center_resume
import fileharbor.shared.generated.resources.download_center_save_dir
import fileharbor.shared.generated.resources.download_center_saved
import fileharbor.shared.generated.resources.download_center_start
import fileharbor.shared.generated.resources.download_center_threads
import fileharbor.shared.generated.resources.download_center_title
import fileharbor.shared.generated.resources.download_center_url_label
import fileharbor.shared.generated.resources.download_center_url_placeholder
import fileharbor.shared.generated.resources.editor_back
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileharbor.core.download.DownloadManager
import zhiqiu.app.fileharbor.download.DownloadStatus
import zhiqiu.app.fileharbor.download.DownloadTaskInfo
import zhiqiu.app.fileharbor.ui.m3.IconButton
import zhiqiu.app.fileharbor.ui.util.rememberWindowSizeClass
import zhiqiu.applewidgets.kmp.oink.basic.OinkButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonSize
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant
import zhiqiu.applewidgets.kmp.oink.basic.OinkIcon
import zhiqiu.applewidgets.kmp.oink.basic.OinkProgress
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.oink.form.OinkTextField
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkRadii
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

/** 主应用下载中心：直链多线程分块下载 + m3u8/HLS 分片合并，与鸿蒙端共用 download-core 核心。 */
@Composable
fun DownloadScreenContent(onBack: () -> Unit) {
    val colors = OinkTheme.colors
    val sizeClass = rememberWindowSizeClass()
    val engine = remember { DownloadManager.engine }
    val tasks = remember { mutableStateListOf<DownloadTaskInfo>() }
    var urlText by remember { mutableStateOf("") }
    var threads by remember { mutableStateOf(4) }
    // 提示文案在 Composable 作用域解析，onClick 中只引用普通字符串
    val emptyUrlHint = stringResource(Res.string.download_center_empty_url)
    val badUrlHint = stringResource(Res.string.download_center_bad_url)
    val notReadyHint = stringResource(Res.string.download_center_not_ready)
    val createdHint = stringResource(Res.string.download_center_created, "")
    var hint by remember { mutableStateOf("") }

    fun refresh() {
        tasks.clear()
        tasks.addAll(engine.listTasks())
    }

    LaunchedEffect(Unit) {
        refresh()
        while (true) {
            delay(400)
            refresh()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.card)
                .padding(horizontal = OinkMetrics.Space2, vertical = OinkMetrics.Space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                OinkIcon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.editor_back),
                )
            }
            OinkText(
                text = stringResource(Res.string.download_center_title),
                style = OinkTheme.textStyles.h3,
            )
            Spacer(Modifier.weight(1f))
            OinkButton(
                text = stringResource(Res.string.download_center_refresh),
                onClick = { refresh() },
                size = OinkButtonSize.Sm,
                variant = OinkButtonVariant.Ghost,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.fill)
                .padding(horizontal = OinkMetrics.Space4, vertical = OinkMetrics.Space2),
        ) {
            OinkText(
                text = hint.ifEmpty { stringResource(Res.string.download_center_hint) },
                style = OinkTheme.textStyles.caption,
                color = colors.text2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val contentPadding = if (sizeClass == zhiqiu.app.fileharbor.ui.util.WindowSizeClass.COMPACT) {
            OinkMetrics.Space3
        } else {
            OinkMetrics.Space5
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(contentPadding),
            verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space3),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.card, RoundedCornerShape(OinkRadii.r3))
                        .padding(contentPadding),
                ) {
                    OinkText(
                        text = stringResource(Res.string.download_center_url_label),
                        style = OinkTheme.textStyles.caption,
                        color = colors.text2,
                    )
                    Spacer(Modifier.height(OinkMetrics.Space2))
                    OinkTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        placeholder = stringResource(Res.string.download_center_url_placeholder),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(OinkMetrics.Space3))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OinkText(
                            text = stringResource(Res.string.download_center_threads),
                            style = OinkTheme.textStyles.body,
                            color = colors.text2,
                        )
                        for (n in listOf(1, 4, 8, 16)) {
                            Spacer(Modifier.width(OinkMetrics.Space2))
                            val selected = threads == n
                            OinkButton(
                                text = "$n",
                                onClick = { threads = n },
                                size = OinkButtonSize.Sm,
                                variant = if (selected) OinkButtonVariant.Primary else OinkButtonVariant.Ghost,
                            )
                        }
                    }
                    Spacer(Modifier.height(OinkMetrics.Space4))
                    OinkButton(
                        text = stringResource(Res.string.download_center_start),
                        onClick = {
                            val url = urlText.trim()
                            val dir = engine.defaultDir
                            hint = when {
                                url.isEmpty() -> emptyUrlHint
                                !url.startsWith("http://") && !url.startsWith("https://") -> badUrlHint
                                !DownloadManager.ensureDefaultDir() -> notReadyHint
                                else -> {
                                    val created = engine.start(url, dir, threads)
                                    urlText = ""
                                    "$createdHint${created.taskId}"
                                }
                            }
                            refresh()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        variant = OinkButtonVariant.Primary,
                    )
                }
            }
            items(tasks, key = { it.taskId }) { task ->
                TaskCard(
                    task = task,
                    onPause = { engine.pause(task.taskId); refresh() },
                    onResume = { engine.resume(task.taskId); refresh() },
                    onCancel = { engine.cancel(task.taskId); refresh() },
                )
            }
            item {
                OinkText(
                    text = stringResource(
                        Res.string.download_center_save_dir,
                        engine.defaultDir.ifEmpty { stringResource(Res.string.download_center_not_ready) },
                    ),
                    style = OinkTheme.textStyles.caption,
                    color = colors.text3,
                    modifier = Modifier.padding(vertical = OinkMetrics.Space2),
                )
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: DownloadTaskInfo,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = OinkTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.card, RoundedCornerShape(OinkRadii.r3))
            .padding(OinkMetrics.Space4),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OinkText(
                text = task.fileName.ifEmpty { task.url },
                style = OinkTheme.textStyles.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(OinkMetrics.Space2))
            val badge = if (task.isM3u8) {
                stringResource(Res.string.download_center_badge_m3u8)
            } else {
                stringResource(Res.string.download_center_badge_threads, task.threadCount)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(OinkRadii.r1))
                    .background(colors.fill)
                    .padding(horizontal = OinkMetrics.Space2, vertical = OinkMetrics.Space1),
            ) {
                OinkText(text = badge, style = OinkTheme.textStyles.caption, color = colors.text2)
            }
        }
        Spacer(Modifier.height(OinkMetrics.Space2))
        OinkProgress(
            progress = task.percent / 100f,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(OinkMetrics.Space2))
        OinkText(
            text = stringResource(Res.string.download_center_progress, task.percent, task.message),
            style = OinkTheme.textStyles.caption,
            color = colors.text2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (task.status == DownloadStatus.Running || task.status == DownloadStatus.Paused) {
            Spacer(Modifier.height(OinkMetrics.Space3))
            Row(horizontalArrangement = Arrangement.spacedBy(OinkMetrics.Space2)) {
                if (task.status == DownloadStatus.Running) {
                    OinkButton(
                        text = stringResource(Res.string.download_center_pause),
                        onClick = onPause,
                        size = OinkButtonSize.Sm,
                        variant = OinkButtonVariant.Soft,
                    )
                } else {
                    OinkButton(
                        text = stringResource(Res.string.download_center_resume),
                        onClick = onResume,
                        size = OinkButtonSize.Sm,
                        variant = OinkButtonVariant.Primary,
                    )
                }
                OinkButton(
                    text = stringResource(Res.string.download_center_cancel),
                    onClick = onCancel,
                    size = OinkButtonSize.Sm,
                    variant = OinkButtonVariant.Ghost,
                )
            }
        }
        if (task.destPath.isNotEmpty() && task.status == DownloadStatus.Done) {
            Spacer(Modifier.height(OinkMetrics.Space2))
            OinkText(
                text = stringResource(Res.string.download_center_saved, task.destPath),
                style = OinkTheme.textStyles.caption,
                color = colors.text3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
