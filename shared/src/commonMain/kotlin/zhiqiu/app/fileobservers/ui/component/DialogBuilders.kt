package zhiqiu.app.fileobservers.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.input_name_invalid
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.ui.m3.Checkbox
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenu
import zhiqiu.app.fileobservers.ui.component.liquidglass.LiquidGlassDropdownMenuItem
import zhiqiu.app.fileobservers.ui.m3.Icon
import zhiqiu.app.fileobservers.ui.m3.MaterialTheme
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextField
import zhiqiu.app.fileobservers.ui.m3.OutlinedTextFieldDefaults
import zhiqiu.app.fileobservers.ui.m3.CircularProgressIndicator
import zhiqiu.app.fileobservers.ui.m3.LocalContentColor
import zhiqiu.app.fileobservers.ui.m3.Surface
import zhiqiu.app.fileobservers.ui.m3.Text
import zhiqiu.app.fileobservers.ui.m3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import zhiqiu.app.fileobservers.ui.util.WindowSizeClass
import zhiqiu.app.fileobservers.ui.util.rememberWindowSizeClass
import kotlinx.coroutines.delay
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import zhiqiu.app.fileobservers.ui.m3.HorizontalDivider
import androidx.compose.ui.text.style.TextAlign
import fileobserverskm.shared.generated.resources.directory_picker_empty
import fileobserverskm.shared.generated.resources.directory_picker_go_up
import fileobserverskm.shared.generated.resources.directory_picker_select_current
import fileobserverskm.shared.generated.resources.directory_picker_title
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import zhiqiu.applewidgets.kmp.oink.basic.OinkButton
import zhiqiu.applewidgets.kmp.oink.basic.OinkButtonVariant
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
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = OinkTheme.colors
    val shape = OinkShape(OinkRadii.r5)
    Column(
        modifier = modifier
            .clip(shape)
            .background(c.surface)
            .border(OinkMetrics.Hairline, c.line, shape)
            .padding(24.dp),
        content = content,
    )
}

@Composable
fun AppDialog(
    onDismiss: () -> Unit,
    title: @Composable ColumnScope.() -> Unit,
    buttons: @Composable RowScope.() -> Unit = {},
    widthFraction: Float? = null,
    maxWidth: Dp = 560.dp,
    /** 可选一行上下文（源路径 / 选中数等），压在标题下 */
    contextLine: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sizeClass = rememberWindowSizeClass()
    val resolvedWidth = widthFraction
        ?: if (sizeClass == WindowSizeClass.COMPACT) 0.92f else 0.62f
    val c = OinkTheme.colors
    AnimatedDialog(visible = true, onDismiss = onDismiss, widthFraction = resolvedWidth, maxWidth = maxWidth) { _ ->
        CompositionLocalProvider(LocalContentColor provides c.text) {
            BoxWithConstraints {
                OinkDialogPaper(modifier = Modifier.heightIn(max = maxHeight)) {
                    title()
                    if (!contextLine.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = contextLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        content()
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = buttons,
                    )
                }
            }
        }
    }
}

@Composable
fun ColumnScope.DialogTitle(text: String) {
    Text(
        text = text,
        style = OinkTheme.textStyles.h3,
        color = OinkTheme.colors.text,
        fontWeight = FontWeight.SemiBold,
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
    modifier: Modifier = Modifier
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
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
        label = { Text(label) },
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
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, modifier = Modifier.weight(1f))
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
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledBorderColor = MaterialTheme.colorScheme.outline
            ),
            enabled = false
        )
        LiquidGlassDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            values.forEach { item ->
                LiquidGlassDropdownMenuItem(
                    text = { Text(displayName(item)) },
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            values.forEach { item ->
                val selected = item == value
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.clickable { onSelect(item) }
                ) {
                    Text(
                        text = displayName(item),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DialogButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        content = content
    )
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
                { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
            } else null,
            supportingText = if (error != null) {
                { Text(text = error, color = MaterialTheme.colorScheme.error) }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )
    }
}


@Composable
internal fun AnimatedDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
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
                if (interactionEnabled) onDismiss()
            },
            properties = PopupProperties(
                focusable = true,
                dismissOnClickOutside = false,
                dismissOnBackPress = true
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                        .then(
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
                        )
                        .background(OinkTheme.colors.scrim)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = interactionEnabled,
                            onClick = onDismiss
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedVisibility(
                        visible = animateVisible,
                        enter = fadeIn(tween(250, delayMillis = 30)) + scaleIn(
                            initialScale = 0.92f,
                            animationSpec = spring(stiffness = 350f, dampingRatio = 0.85f)
                        ),
                        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f),
                        modifier = Modifier
                            .fillMaxWidth(widthFraction)
                            .then(if (maxWidth != null) Modifier.widthIn(max = maxWidth) else Modifier)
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
fun RowScope.DialogTextButton(
    label: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
    enabled: Boolean = true
) {
    OinkButton(
        text = label,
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
    content: (@Composable () -> Unit)? = null
) {
    if (content != null) {
        OinkButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            variant = OinkButtonVariant.Accent,
        ) {
            content()
        }
    } else {
        OinkButton(
            text = label,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            variant = OinkButtonVariant.Accent,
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
            CircularProgressIndicator()
            Spacer(modifier = Modifier.width(16.dp))
            Text(message)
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
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            if (progress in 0..100) {
                // 有确定进度：用 macOS 风格进度条，去掉冗余的转圈圈
                MacProgressIndicator(progress = progress / 100f)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (speed.isNotBlank()) "$progress% · $speed" else "$progress%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                // 不确定进度：macOS 风格滑动条（同样不显示转圈圈）
                MacProgressIndicator(progress = null)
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
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp).fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            if (isLoading) {
                CircularProgressIndicator(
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
                            Text(
                                text = stringResource(Res.string.directory_picker_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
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
            imageVector = if (isParent) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}
