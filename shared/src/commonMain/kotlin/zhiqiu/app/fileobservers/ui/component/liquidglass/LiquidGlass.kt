package zhiqiu.app.fileobservers.ui.component.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kashif_e.backdrop.Backdrop
import com.kashif_e.backdrop.backdrops.layerBackdrop
import com.kashif_e.backdrop.backdrops.rememberLayerBackdrop
import com.kashif_e.backdrop.drawBackdrop
import com.kashif_e.backdrop.effects.blur

/**
 * 与 ClipSync 相同：真正的 backdrop blur 采样源。
 * 菜单/浮层必须在同窗 Popup 里，才能采到这里的 [Backdrop]。
 */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * 根节点：把整棵 UI 放进 layerBackdrop，Glass 才能模糊到背后内容。
 */
@Composable
fun AppBackdropRoot(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    if (!liquidGlassBackdropSupported) {
        CompositionLocalProvider(LocalBackdrop provides null) {
            Box(modifier = modifier.fillMaxSize(), content = content)
        }
        return
    }
    val backdrop = rememberLayerBackdrop()
    CompositionLocalProvider(LocalBackdrop provides backdrop) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
            content = content,
        )
    }
}

/**
 * ClipSync [GlassCard] 同款：drawBackdrop + blur + 近不透明雾面。
 * 无 backdrop 时退回实色圆角块，避免预览/测试崩溃。
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    /** 叠在 blur 上的雾面；菜单/对话框用近不透明色做磨砂。 */
    surface: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    blurRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalBackdrop.current
    Box(
        if (backdrop != null) {
            modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = { blur(blurRadius.toPx()) },
                onDrawSurface = { drawRect(surface) },
            )
        } else {
            modifier
                .clip(shape)
                .background(surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape)
        },
    ) {
        content()
    }
}
