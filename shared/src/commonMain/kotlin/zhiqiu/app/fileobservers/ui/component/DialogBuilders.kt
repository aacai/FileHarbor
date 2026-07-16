package zhiqiu.app.fileobservers.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
fun AppDialog(
    onDismiss: () -> Unit,
    title: @Composable ColumnScope.() -> Unit,
    buttons: @Composable RowScope.() -> Unit = {},
    widthFraction: Float? = null,
    maxWidth: Dp = 560.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val sizeClass = rememberWindowSizeClass()
    val resolvedWidth = widthFraction
        ?: if (sizeClass == WindowSizeClass.COMPACT) 0.92f else 0.62f
    AnimatedDialog(visible = true, onDismiss = onDismiss, widthFraction = resolvedWidth, maxWidth = maxWidth) { _ ->
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                title()
                Spacer(modifier = Modifier.height(16.dp))
                content()
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    content = buttons
                )
            }
        }
    }
}

@Composable
fun ColumnScope.DialogTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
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
    displayName: (T) -> String,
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
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            values.forEach { item ->
                DropdownMenuItem(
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
    displayName: (T) -> String,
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
                        .background(Color.Black.copy(alpha = 0.32f))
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
    TextButton(onClick = onClick, enabled = enabled) {
        Text(
            text = label,
            color = if (isDestructive && enabled) MaterialTheme.colorScheme.error
            else Color.Unspecified
        )
    }
}

@Composable
fun RowScope.DialogOutlinedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RowScope.DialogPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: (@Composable () -> Unit)? = null
) {
    Button(onClick = onClick, modifier = modifier, enabled = enabled) {
        if (content != null) content() else Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                if (progress in 0..100) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (speed.isNotBlank()) "$progress% · $speed" else "$progress%",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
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
            DialogTextButton(
                label = confirmLabel,
                onClick = onConfirm,
                isDestructive = destructive
            )
        }
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}