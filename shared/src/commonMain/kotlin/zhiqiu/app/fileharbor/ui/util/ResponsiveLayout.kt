package zhiqiu.app.fileharbor.ui.util

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics

/** Width rules for the content area of a component, including panes inside a larger window. */
internal object ResponsiveLayout {
    val NarrowPaneWidth = 360.dp
    private val WideDialogWidth = 480.dp
    val EditorSaveLabelWidth = 450.dp
    val EditorHistoryWidth = 560.dp
    val PhoneFileRowHeight = OinkMetrics.ItemHeight
    val PhoneToolbarIconSize = OinkMetrics.Space4
    val PhoneToolbarHeight = OinkMetrics.HeightMd
    val PhoneToolbarActionVisualHeight = OinkMetrics.HeightSm
    val PhoneFileNameSize = 11.sp
    val PhoneFileMetadataSize = 10.sp
    val PhoneEditorTitleSize = 12.sp

    fun isNarrowPane(width: Dp): Boolean = width < NarrowPaneWidth

    fun dialogWidthFraction(size: WindowSizeClass): Float = when (size) {
        WindowSizeClass.COMPACT -> 0.94f
        WindowSizeClass.MEDIUM -> 0.78f
        WindowSizeClass.EXPANDED -> 0.62f
    }

    fun dialogPadding(width: Dp, height: Dp): Dp = when {
        height < NarrowPaneWidth || isNarrowPane(width) -> OinkMetrics.Space3
        width < WideDialogWidth -> OinkMetrics.Space5
        else -> OinkMetrics.Space6
    }
}
