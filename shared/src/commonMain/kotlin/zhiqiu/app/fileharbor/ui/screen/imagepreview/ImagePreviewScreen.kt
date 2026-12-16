package zhiqiu.app.fileharbor.ui.screen.imagepreview
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.SubcomposeAsyncImage
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.image_details
import fileharbor.shared.generated.resources.editor_back
import fileharbor.shared.generated.resources.image_preview_next
import fileharbor.shared.generated.resources.image_preview_previous
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.basic.PaginationDefaults
import zhiqiu.applewidgets.kmp.oink.basic.OinkPagination
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import zhiqiu.app.fileharbor.core.util.needsPlatformImageDecoder
import zhiqiu.app.fileharbor.extractImageThumbnail

private val IMAGE_EXTENSIONS = setOf(
    "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "ico",
    "tiff", "tif", "avif", "heic", "heif"
)

private fun isImageFile(file: File): Boolean {
    val ext = file.extension.lowercase()
    return ext in IMAGE_EXTENSIONS
}

private fun isImageFileByPath(path: String): Boolean {
    val ext = path.substringAfterLast('.', "").lowercase()
    return ext in IMAGE_EXTENSIONS
}

@Composable
fun ImagePreviewContent(
    imagePaths: List<String>,
    initialIndex: Int,
    onBack: () -> Unit
) {
    val lastIndex = (imagePaths.size - 1).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, lastIndex),
        pageCount = { imagePaths.size }
    )
    val scope = rememberCoroutineScope()
    var detailsPath by remember(imagePaths) { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    var systemBarsVisible by remember { mutableStateOf(true) }
    var isZoomed by remember { mutableStateOf(false) }
    val barsAlpha by animateFloatAsState(
        targetValue = if (systemBarsVisible) 1f else 0f,
        animationSpec = tween(250),
        label = "bars_alpha"
    )

    val currentPage = pagerState.currentPage
    val targetPage = pagerState.targetPage

    fun switchTo(index: Int) {
        val next = index.coerceIn(0, lastIndex)
        if (next == pagerState.targetPage) return
        scope.launch {
            runCatching { pagerState.animateScrollToPage(next) }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionLeft, Key.DirectionUp -> {
                        if (pagerState.targetPage <= 0) {
                            false
                        } else {
                            switchTo(pagerState.targetPage - 1)
                            true
                        }
                    }
                    Key.DirectionRight, Key.DirectionDown -> {
                        if (pagerState.targetPage >= lastIndex) {
                            false
                        } else {
                            switchTo(pagerState.targetPage + 1)
                            true
                        }
                    }
                    else -> false
                }
            }
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isZoomed,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val imagePath = imagePaths[page]
            key(imagePath) {
                ZoomableImage(
                    imagePath = imagePath,
                    onSingleTap = { systemBarsVisible = !systemBarsVisible },
                    onZoomChanged = { isZoomed = it },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .graphicsLayer { alpha = barsAlpha }
                .zIndex(2f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, enabled = systemBarsVisible) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.editor_back),
                    tint = Color.White,
                )
            }
            val path = imagePaths.getOrNull(currentPage)
            BasicText(
                text = path?.let { File(it).name }.orEmpty(),
                modifier = Modifier.weight(1f),
                style = OinkTheme.textStyles.label.copy(color = Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = { detailsPath = path },
                enabled = path != null && systemBarsVisible,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(Res.string.image_details),
                    tint = Color.White,
                )
            }
        }

        // Bottom page controls
        if (imagePaths.size > 1) {
            val transparent = Color.White.copy(alpha = 0f)
            val paginationColors = PaginationDefaults.colors()
            OinkPagination(
                page = targetPage + 1,
                pageCount = imagePaths.size,
                onPageChange = { switchTo(it - 1) },
                previousLabel = stringResource(Res.string.image_preview_previous),
                nextLabel = stringResource(Res.string.image_preview_next),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
                    .graphicsLayer { alpha = barsAlpha }
                    .zIndex(2f)
                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                    .padding(horizontal = OinkMetrics.Space2, vertical = OinkMetrics.Space1),
                compact = true,
                summaryLabel = { _, total -> "${currentPage + 1} / $total" },
                colors = paginationColors.copy(
                    gap = Color.White,
                    page = paginationColors.page.copy(
                        containerColor = transparent,
                        contentColor = Color.White,
                        disabledContainerColor = transparent,
                        disabledContentColor = Color.White.copy(alpha = 0.4f),
                        hoveredContainerColor = Color.White.copy(alpha = 0.12f),
                    ),
                ),
            )
        }
    }
    detailsPath?.let { path ->
        ImageDetailsDialog(path = path, onDismiss = { detailsPath = null })
    }

}

@Composable
private fun ZoomableImage(
    imagePath: String,
    onSingleTap: () -> Unit,
    onZoomChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember(imagePath) { mutableFloatStateOf(1f) }
    var offsetX by remember(imagePath) { mutableFloatStateOf(0f) }
    var offsetY by remember(imagePath) { mutableFloatStateOf(0f) }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.01f)
    }

    val animatedScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = tween(150),
        label = "scale"
    )
    val animatedOffsetX by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = tween(150),
        label = "offsetX"
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = offsetY,
        animationSpec = tween(150),
        label = "offsetY"
    )

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(imagePath) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.isConsumed }) continue

                        val pressedCount = event.changes.count { it.pressed }
                        when {
                            pressedCount >= 2 -> {
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val newScale = (scale * zoomChange).coerceIn(1f, 5f)
                                if (newScale > 1f) {
                                    val maxOffsetX = (newScale - 1f) * size.width / 2f
                                    val maxOffsetY = (newScale - 1f) * size.height / 2f
                                    offsetX = (offsetX + panChange.x * newScale)
                                        .coerceIn(-maxOffsetX, maxOffsetX)
                                    offsetY = (offsetY + panChange.y * newScale)
                                        .coerceIn(-maxOffsetY, maxOffsetY)
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                                scale = newScale
                                event.changes.forEach { if (it.pressed) it.consume() }
                            }
                            pressedCount == 1 && scale > 1f -> {
                                val change = event.changes.first { it.pressed }
                                val pan = change.position - change.previousPosition
                                val maxOffsetX = (scale - 1f) * size.width / 2f
                                val maxOffsetY = (scale - 1f) * size.height / 2f
                                offsetX = (offsetX + pan.x * scale).coerceIn(-maxOffsetX, maxOffsetX)
                                offsetY = (offsetY + pan.y * scale).coerceIn(-maxOffsetY, maxOffsetY)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(imagePath) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        if (scale > 1.01f) {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        } else {
                            scale = 2.5f
                            val maxOffsetX = (2.5f - 1f) * size.width / 2f
                            val maxOffsetY = (2.5f - 1f) * size.height / 2f
                            val centerOffsetX = (size.width / 2f - tapOffset.x) * 1.5f
                            val centerOffsetY = (size.height / 2f - tapOffset.y) * 1.5f
                            offsetX = centerOffsetX.coerceIn(-maxOffsetX, maxOffsetX)
                            offsetY = centerOffsetY.coerceIn(-maxOffsetY, maxOffsetY)
                        }
                    },
                    onTap = { onSingleTap() }
                )
            }
    ) {
        PreviewImage(
            imagePath = imagePath,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    translationX = animatedOffsetX
                    translationY = animatedOffsetY
                }
        )
    }
}

private const val PREVIEW_IMAGE_MAX_SIZE = 4096

@Composable
private fun PreviewImage(
    imagePath: String,
    modifier: Modifier = Modifier,
) {
    val usePlatformDecoder = remember(imagePath) { needsPlatformImageDecoder(File(imagePath).name) }
    if (usePlatformDecoder) {
        var bitmap by remember(imagePath) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(imagePath) {
            bitmap = withContext(Dispatchers.IO + NonCancellable) {
                extractImageThumbnail(imagePath, PREVIEW_IMAGE_MAX_SIZE)
            }
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier,
            )
        } else {
            Box(
                modifier = modifier.background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "加载中…",
                    style = OinkTheme.textStyles.body.copy(color = Color.White.copy(alpha = 0.7f))
                )
            }
        }
    } else {
        SubcomposeAsyncImage(
            model = File(imagePath),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
            loading = {
                Box(
                    modifier = Modifier.background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "加载中…",
                        style = OinkTheme.textStyles.body.copy(color = Color.White.copy(alpha = 0.7f))
                    )
                }
            },
            error = {
                Box(
                    modifier = Modifier.background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "无法加载图片",
                        style = OinkTheme.textStyles.body.copy(color = Color.White.copy(alpha = 0.7f))
                    )
                }
            },
        )
    }
}
