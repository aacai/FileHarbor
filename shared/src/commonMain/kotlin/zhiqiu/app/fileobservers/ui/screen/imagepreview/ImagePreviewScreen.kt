package zhiqiu.app.fileobservers.ui.screen.imagepreview

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.SubcomposeAsyncImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.core.util.needsPlatformImageDecoder
import zhiqiu.app.fileobservers.extractImageThumbnail

data class ImagePreviewScreen(
    val imagePaths: List<String>,
    val initialIndex: Int = 0
) : Screen {

    override val key = uniqueScreenKey

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val initialPath = imagePaths.getOrNull(initialIndex)
        // 保持传入顺序（列表已按用户排序）；扩展名过滤失败时回退原列表，避免空白页像「点了没反应」
        val displayPaths = remember(imagePaths) {
            val filtered = imagePaths.filter { isImageFileByPath(it) }
            filtered.ifEmpty { imagePaths }
        }
        val startIndex = remember(displayPaths, initialPath, initialIndex) {
            initialPath?.let { displayPaths.indexOf(it) }?.takeIf { it >= 0 }
                ?: initialIndex.coerceIn(0, (displayPaths.size - 1).coerceAtLeast(0))
        }
        if (displayPaths.isNotEmpty()) {
            ImagePreviewContent(
                imagePaths = displayPaths,
                initialIndex = startIndex,
                onBack = { navigator.pop() }
            )
        }
    }
}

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
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (imagePaths.size - 1).coerceAtLeast(0)),
        pageCount = { imagePaths.size }
    )
    var systemBarsVisible by remember { mutableStateOf(true) }
    var isZoomed by remember { mutableStateOf(false) }
    val barsAlpha by animateFloatAsState(
        targetValue = if (systemBarsVisible) 1f else 0f,
        animationSpec = tween(250),
        label = "bars_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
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

        // Top bar content
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .align(Alignment.TopStart)
                .graphicsLayer { alpha = barsAlpha }
                .zIndex(2f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 16.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                val currentPage = pagerState.currentPage
                val name = File(imagePaths[currentPage]).name
                Text(
                    text = name,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        // Bottom page indicator
        if (imagePaths.size > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
                    .graphicsLayer { alpha = barsAlpha }
                    .zIndex(2f)
                    .background(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${imagePaths.size}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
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
                Text(
                    text = "加载中…",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium,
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
                    Text(
                        text = "加载中…",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            error = {
                Box(
                    modifier = Modifier.background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "无法加载图片",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
        )
    }
}
