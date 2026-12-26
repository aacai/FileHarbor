package zhiqiu.app.fileharbor.ui.component

import zhiqiu.app.fileharbor.ui.util.FileTypeIcons
import zhiqiu.app.fileharbor.ui.util.ResponsiveLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import fileharbor.shared.generated.resources.Res
import fileharbor.shared.generated.resources.cancel
import fileharbor.shared.generated.resources.input_name_invalid
import org.jetbrains.compose.resources.stringResource
import zhiqiu.applewidgets.kmp.oink.basic.OinkSpinner
import zhiqiu.app.fileharbor.ui.m3.Checkbox
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileharbor.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileharbor.ui.m3.Icon
import zhiqiu.app.fileharbor.ui.m3.MaterialTheme
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextField
import zhiqiu.app.fileharbor.ui.m3.OutlinedTextFieldDefaults
import zhiqiu.app.fileharbor.ui.m3.LocalContentColor
import zhiqiu.app.fileharbor.ui.basic.Surface
import zhiqiu.app.fileharbor.ui.m3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import zhiqiu.app.fileharbor.ui.util.rememberWindowSizeClass
import kotlinx.coroutines.delay
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import zhiqiu.app.fileharbor.ui.m3.HorizontalDivider
import androidx.compose.ui.text.style.TextAlign
import fileharbor.shared.generated.resources.directory_picker_empty
import fileharbor.shared.generated.resources.directory_picker_go_up
import fileharbor.shared.generated.resources.directory_picker_select_current
import fileharbor.shared.generated.resources.directory_picker_title
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import zhiqiu.applewidgets.kmp.liquid.LiquidGlassScrim
import zhiqiu.applewidgets.kmp.oink.basic.OinkButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonSize
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonState
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant
import zhiqiu.applewidgets.kmp.oink.basic.OinkChip
import zhiqiu.applewidgets.kmp.oink.basic.OinkProgress
import zhiqiu.applewidgets.kmp.oink.basic.OinkSwitch
import zhiqiu.applewidgets.kmp.oink.basic.OinkText
import zhiqiu.applewidgets.kmp.overlay.DialogActions
import zhiqiu.applewidgets.kmp.overlay.DialogContent
import zhiqiu.applewidgets.kmp.oink.theme.OinkMetrics
import zhiqiu.applewidgets.kmp.oink.theme.OinkRadii
import zhiqiu.applewidgets.kmp.oink.theme.OinkShape
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme

/**
 * Oink 对话框纸面：超椭圆 r5、发丝线边框、扁平无阴影（对齐 okui [OinkDialog]）。
 */
@Composable
fun OinkDialogPaper(
    modifier: Modifier = Modifier,
    contentPadding: Dp = OinkMetrics.Space6,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = OinkTheme.colors
    val shape = OinkShape(OinkRadii.r5)
    Column(
        modifier = modifier
            .clip(shape)
            .background(c.surface)
            .border(OinkMetrics.Hairline, c.line, shape)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * 通用弹窗布局骨架：统一遮罩、进出场动画、纸面、响应式宽度/内边距、键盘与导航栏边距、
 * 标题/内容/按钮三段插槽。新弹窗只需填充 [header]、[content]、[actions] 等 composable，
 * 不要另写 [Popup] / [LiquidGlassScrim] / [OinkDialogPaper]。
 *
 * 与 [AppDialog] 的区别：[AppDialog] 是固定「标题 + 内容 + 按钮行」的常用入口，
 * 本函数允许完全自定义三段插槽（例如头部带图标与关闭按钮、底部自定义布局）。
 */
@Composable
fun AppDialogLayout(
    onDismiss: () -> Unit,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
    widthFraction: Float? = null,
    maxWidth: Dp = 560.dp,
    /** false 时点遮罩、按返回键都不会关闭，只能由按钮处理 */
    dismissible: Boolean = true,
    /** 长按唤出时忽略本次按下的抬起，避免松手即关闭或误触菜单项 */
    guardInitialPointerUp: Boolean = false,
    scrollContent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sizeClass = rememberWindowSizeClass()
    val resolvedWidth = widthFraction ?: ResponsiveLayout.dialogWidthFraction(sizeClass)
    AnimatedDialog(
        visible = true,
        onDismiss = onDismiss,
        dismissible = dismissible,
        guardInitialPointerUp = guardInitialPointerUp,
        widthFraction = resolvedWidth,
        maxWidth = maxWidth,
    ) { _ ->
        AppDialogSurface(
            modifier = modifier,
            header = header,
            actions = actions,
            scrollContent = scrollContent,
            content = content,
        )
    }
}

@Composable
fun AppDialog(
    onDismiss: () -> Unit,
    title: @Composable ColumnScope.() -> Unit,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    widthFraction: Float? = null,
    maxWidth: Dp = 560.dp,
    /** 可选一行上下文（源路径 / 选中数等），压在标题下 */
    contextLine: String? = null,
    /** false 时点遮罩、按返回键都不会关闭，只能由按钮处理 */
    dismissible: Boolean = true,
    scrollContent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = OinkTheme.colors
    AppDialogLayout(
        onDismiss = onDismiss,
        header = {
            title()
            if (!contextLine.isNullOrBlank()) {
                BasicText(
                    text = contextLine,
                    modifier = Modifier.padding(top = OinkMetrics.Space1),
                    style = OinkTheme.textStyles.caption.copy(color = colors.text2),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        actions = buttons?.let { rowButtons -> { DialogActions(content = rowButtons) } },
        widthFraction = widthFraction,
        maxWidth = maxWidth,
        dismissible = dismissible,
        scrollContent = scrollContent,
        content = content,
    )
}

private val LocalCompactDialog = staticCompositionLocalOf { false }

@Composable
internal fun AppDialogSurface(
    header: (@Composable ColumnScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
    scrollContent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OinkTheme.colors
    BoxWithConstraints(modifier = modifier.fillMaxWidth().imePadding()) {
        CompositionLocalProvider(
            LocalContentColor provides colors.text,
            LocalCompactDialog provides ResponsiveLayout.isNarrowPane(maxWidth),
        ) {
            OinkDialogPaper(contentPadding = ResponsiveLayout.dialogPadding(maxWidth, maxHeight)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(OinkMetrics.Space2),
                ) {
                    header?.invoke(this)
                    if (scrollContent) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            content = content,
                        )
                    } else {
                        content()
                    }
                    actions?.invoke(this)
                }
            }
        }
    }
}

@Composable
fun ColumnScope.DialogTitle(text: String) {
    BasicText(
        text = text,
        style = OinkTheme.textStyles.label.copy(color = OinkTheme.colors.text, fontWeight = FontWeight.SemiBold),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun DialogInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { BasicText(
            text = label,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun DialogOutlinedInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { BasicText(
            text = label,
            style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
        ) },
        singleLine = singleLine,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun DialogCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OinkSwitch(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(10.dp))
        OinkText(
            text = label,
            style = OinkTheme.textStyles.body,
            color = OinkTheme.colors.text,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun <T> DialogDropdownField(
    value: T,
    values: List<T>,
    label: String,
    displayName: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = displayName(value),
            onValueChange = {},
            readOnly = true,
            label = { BasicText(
                text = label,
                style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
            ) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = OinkTheme.colors.text,
                disabledLabelColor = OinkTheme.colors.text2,
                disabledTrailingIconColor = OinkTheme.colors.text2,
                disabledBorderColor = OinkTheme.colors.line2
            ),
            enabled = false
        )
        LiquidGlassDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            values.forEach { item ->
                LiquidGlassDropdownMenuItem(
                    text = { BasicText(
                        text = displayName(item),
                        style = OinkTheme.textStyles.body.copy(color = LocalContentColor.current)
                    ) },
                    onClick = { onSelect(item); expanded = false }
                )
            }
        }
    }
}

@Composable
fun <T> DialogSegmentedField(
    value: T,
    values: List<T>,
    label: String,
    displayName: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            OinkText(
                text = label,
                style = OinkTheme.textStyles.caption,
                color = OinkTheme.colors.text2,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            values.forEach { item ->
                OinkChip(
                    label = displayName(item),
                    selected = item == value,
                    onClick = { onSelect(item) },
                )
            }
        }
    }
}

@Composable
fun DialogButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    DialogActions(modifier = modifier, content = content)
}

/**
 * 文件名合法性校验：非空且不包含 / \ : * ? " < > |。
 * 返回 true 表示合法。
 */
fun filenameValidator(name: String): Boolean {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return false
    return !trimmed.any { it == '/' || it == '\\' || it == ':' || it == '*' || it == '?' ||
                it == '"' || it == '<' || it == '>' || it == '|' }
}

/**
 * 通用输入对话框（重命名、目录名、配置项等复用）。
 * - 使用 OutlinedTextField + 图标，样式统一美观
 * - 通过 [validate] 校验（默认仅非空），非法时禁用确认并展示错误提示
 *
 * @param leadingIcon 可选的前置图标，默认用 Edit 图标
 * @param validate (trimmed 后的输入) -> 错误文案；返回 null 表示合法
 * @param positiveLabel 确认按钮文案
 */
@Composable
fun InputDialog(
    title: String,
    initialValue: String,
    positiveLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    negativeLabel: String? = null,
    leadingIcon: @Composable (() -> Unit)? = { Icon(Icons.Default.Edit, contentDescription = null) },
    validate: @Composable (String) -> String? = { if (it.isBlank()) stringResource(Res.string.input_name_invalid) else null }
) {
    var value by remember { mutableStateOf(initialValue) }
    val error = validate(value.trim())

    AppDialog(
        onDismiss = onDismiss,
        scrollContent = true,
        title = { DialogTitle(title) },
        buttons = {
            if (negativeLabel != null) {
                DialogTextButton(label = negativeLabel, onClick = onDismiss)
            } else {
                DialogTextButton(label = stringResource(Res.string.cancel), onClick = onDismiss)
            }
            DialogPrimaryButton(
                label = positiveLabel,
                onClick = { if (error == null) onConfirm(value.trim()) },
                enabled = error == null
            )
        }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            singleLine = true,
            isError = error != null,
            leadingIcon = leadingIcon,
            trailingIcon = if (error != null) {
                { Icon(Icons.Default.Warning, contentDescription = null, tint = OinkTheme.colors.danger) }
            } else null,
            supportingText = if (error != null) {
                { BasicText(text = error, style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.danger)) }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )
    }
}


@Composable
internal fun AnimatedDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    /** false 时点遮罩、按返回键都不关闭，只能由对话框按钮主动处理 */
    dismissible: Boolean = true,
    /** 长按唤出时忽略本次按下的抬起，避免松手即关闭或误触菜单项 */
    guardInitialPointerUp: Boolean = false,
    widthFraction: Float = 0.60f,
    maxWidth: Dp? = null,
    content: @Composable (interactionEnabled: Boolean) -> Unit
) {
    var isShowing by remember { mutableStateOf(false) }
    var animateVisible by remember { mutableStateOf(false) }
    var interactionEnabled by remember { mutableStateOf(!guardInitialPointerUp) }

    LaunchedEffect(visible) {
        if (visible) {
            isShowing = true
            animateVisible = true
            if (guardInitialPointerUp) {
                interactionEnabled = false
            }
        } else if (isShowing) {
            animateVisible = false
        }
    }

    LaunchedEffect(visible, guardInitialPointerUp) {
        if (visible && guardInitialPointerUp) {
            interactionEnabled = false
        }
    }

    if (isShowing) {
        Popup(
            alignment = Alignment.Center,
            onDismissRequest = {
                if (dismissible && interactionEnabled) onDismiss()
            },
            properties = PopupProperties(
                focusable = true,
                dismissOnClickOutside = false,
                dismissOnBackPress = dismissible
            )
        ) {
            LiquidGlassScrim(
                color = OinkTheme.colors.scrim,
                onClick = { if (dismissible && interactionEnabled) onDismiss() },
                modifier = Modifier.then(
                    if (guardInitialPointerUp && !interactionEnabled) {
                        Modifier.pointerInput(Unit) {
                            awaitEachGesture {
                                waitForUpOrCancellation()
                            }
                            interactionEnabled = true
                        }
                    } else {
                        Modifier
                    }
                ),
                contentAlignment = Alignment.Center,
            ) {
                BoxWithConstraints {
                    val dialogWidth = minOf(this.maxWidth * widthFraction, maxWidth ?: this.maxWidth)
                    AnimatedVisibility(
                        visible = animateVisible,
                        enter = fadeIn(tween(250, delayMillis = 30)) + scaleIn(
                            initialScale = 0.92f,
                            animationSpec = spring(stiffness = 350f, dampingRatio = 0.85f)
                        ),
                        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f),
                        modifier = Modifier
                            .width(dialogWidth)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        content(interactionEnabled)
                    }
                }
            }
        }

        LaunchedEffect(animateVisible, guardInitialPointerUp, interactionEnabled) {
            if (!animateVisible) {
                delay(200)
                isShowing = false
                onDismiss()
            } else if (guardInitialPointerUp && !interactionEnabled) {
                // 兜底：若未收到 pointer up（例如触摸板/模拟器），最多等待 500ms
                delay(500)
                interactionEnabled = true
            }
        }
    }
}

@Composable
private fun dialogButtonSize(): OinkButtonSize =
    if (LocalCompactDialog.current) OinkButtonSize.Sm else OinkButtonSize.Md

@Composable
fun RowScope.DialogTextButton(
    label: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
    enabled: Boolean = true
) {
    OinkButton(
        text = label,
        size = dialogButtonSize(),
        minHeight = OinkMetrics.HeightMd,
        onClick = onClick,
        enabled = enabled,
        variant = if (isDestructive) OinkButtonVariant.Danger else OinkButtonVariant.Soft,
    )
}

@Composable
fun RowScope.DialogOutlinedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OinkButton(
        text = label,
        size = dialogButtonSize(),
        minHeight = OinkMetrics.HeightMd,
        onClick = onClick,
        modifier = modifier,
        variant = OinkButtonVariant.Outline,
    )
}

@Composable
fun RowScope.DialogPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    state: OinkButtonState = OinkButtonState.Idle,
    content: (@Composable () -> Unit)? = null
) {
    if (content != null) {
        OinkButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            size = dialogButtonSize(),
            minHeight = OinkMetrics.HeightMd,
            variant = OinkButtonVariant.Accent,
            state = state,
        ) {
            content()
        }
    } else {
        OinkButton(
            text = label,
            size = dialogButtonSize(),
            minHeight = OinkMetrics.HeightMd,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            variant = OinkButtonVariant.Accent,
            state = state,
        )
    }
}

@Composable
fun LoadingDialog(
    message: String,
    title: String? = null
) {
    AppDialog(
        onDismiss = {},
        title = {
            if (title != null) DialogTitle(title)
        },
        buttons = {}
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OinkSpinner(size = 24.dp)
            Spacer(modifier = Modifier.width(16.dp))
            BasicText(message, style = OinkTheme.textStyles.body)
        }
    }
}

@Composable
fun ProgressLoadingDialog(
    title: String,
    message: String,
    progress: Int = -1,
    speed: String = "",
    cancelLabel: String? = null,
    onCancel: (() -> Unit)? = null
) {
    AppDialog(
        onDismiss = {},
        title = {
            if (title.isNotBlank()) DialogTitle(title)
        },
        buttons = {
            if (onCancel != null && cancelLabel != null) {
                DialogTextButton(label = cancelLabel, onClick = onCancel)
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OinkText(message, style = OinkTheme.textStyles.body, color = OinkTheme.colors.text)
            Spacer(Modifier.height(12.dp))
            val percentage = progress.takeIf { it in 0..100 }
            OinkProgress(progress = percentage?.let { it / 100f })
            val details = listOfNotNull(percentage?.let { "$it%" }, speed.takeIf { it.isNotBlank() })
                .joinToString(" · ")
            if (details.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                OinkText(
                    text = details,
                    style = OinkTheme.textStyles.caption,
                    color = OinkTheme.colors.accentText,
                )
            }
        }
    }
}

@Composable
fun MessageDialog(
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    title: String? = null,
    dismissLabel: String? = null,
    onDismiss: () -> Unit = onConfirm,
    destructive: Boolean = false
) {
    AppDialog(
        onDismiss = onDismiss,
        scrollContent = true,
        title = {
            if (title != null) DialogTitle(title)
        },
        buttons = {
            if (dismissLabel != null) {
                DialogTextButton(label = dismissLabel, onClick = onDismiss)
            }
            if (destructive) {
                DialogTextButton(label = confirmLabel, onClick = onConfirm, isDestructive = true)
            } else {
                DialogPrimaryButton(label = confirmLabel, onClick = onConfirm)
            }
        }
    ) {
        BasicText(
            text = message,
            style = OinkTheme.textStyles.body.copy(color = OinkTheme.colors.text2)
        )
    }
}

@Composable
fun DirectoryPickerDialog(
    initialPath: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var currentPath by remember { mutableStateOf(initialPath) }
    var directories by remember { mutableStateOf<List<File>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(currentPath) {
        isLoading = true
        directories = withContext(Dispatchers.IO) {
            File(currentPath)
                .listFiles()
                ?.filter { it.isDirectory && !it.name.startsWith(".") }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
        }
        isLoading = false
    }

    AppDialog(
        onDismiss = onDismiss,
        title = { DialogTitle(stringResource(Res.string.directory_picker_title)) },
        buttons = {
            DialogTextButton(
                label = stringResource(Res.string.cancel),
                onClick = onDismiss
            )
            DialogTextButton(
                label = stringResource(Res.string.directory_picker_select_current),
                onClick = { onConfirm(currentPath) }
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                tonalElevation = 2.dp,
                color = OinkTheme.colors.well,
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicText(
                    text = currentPath,
                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp).fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            if (isLoading) {
                OinkSpinner(
                    size = 28.dp,
                    modifier = Modifier
                        .padding(vertical = 24.dp)
                        .align(Alignment.CenterHorizontally)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    val parent = File(currentPath).parentFile
                    if (parent != null) {
                        item(key = "..") {
                            DirectoryRow(
                                name = stringResource(Res.string.directory_picker_go_up),
                                isParent = true,
                                onClick = { currentPath = parent.absolutePath }
                            )
                        }
                    }
                    if (directories.isEmpty()) {
                        item(key = "empty") {
                            BasicText(
                                text = stringResource(Res.string.directory_picker_empty),
                                style = OinkTheme.textStyles.body.copy(
                                    color = OinkTheme.colors.text2,
                                    textAlign = TextAlign.Center,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(directories, key = { it.absolutePath }) { dir ->
                            DirectoryRow(
                                name = dir.name,
                                onClick = { currentPath = dir.absolutePath }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryRow(
    name: String,
    isParent: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Icon(
            imageVector = if (isParent) Icons.AutoMirrored.Filled.KeyboardArrowRight
            else FileTypeIcons.iconFor(name, isDirectory = true),
            contentDescription = null,
            tint = OinkTheme.colors.accent
        )
        Spacer(modifier = Modifier.width(12.dp))
        BasicText(
            text = name,
            style = OinkTheme.textStyles.body,
            modifier = Modifier.weight(1f)
        )
    }
}
