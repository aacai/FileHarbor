package zhiqiu.app.fileobservers.ui.screen.filelist

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.cfg_obfuscate_dex_progress
import fileobserverskm.shared.generated.resources.cfg_obfuscate_processing_title
import fileobserverskm.shared.generated.resources.cancel
import fileobserverskm.shared.generated.resources.cfg_obfuscate_cancel
import fileobserverskm.shared.generated.resources.cfg_obfuscate_cancel_confirm_msg
import fileobserverskm.shared.generated.resources.cfg_obfuscate_cancel_confirm_title
import fileobserverskm.shared.generated.resources.cfg_obfuscate_current_class
import fileobserverskm.shared.generated.resources.cfg_obfuscate_dex_file
import fileobserverskm.shared.generated.resources.cfg_obfuscate_phase_assembling
import fileobserverskm.shared.generated.resources.cfg_obfuscate_phase_completed
import fileobserverskm.shared.generated.resources.cfg_obfuscate_phase_disassembling
import fileobserverskm.shared.generated.resources.cfg_obfuscate_phase_loading
import fileobserverskm.shared.generated.resources.cfg_obfuscate_phase_transforming
import fileobserverskm.shared.generated.resources.cfg_obfuscate_phase_writing
import fileobserverskm.shared.generated.resources.confirm
import org.jetbrains.compose.resources.stringResource
import zhiqiu.app.fileobservers.core.util.ObfuscationPhase
import zhiqiu.app.fileobservers.core.util.ObfuscationProgress

@Composable
fun ObfuscationProgressDialog(
    progress: ObfuscationProgress,
    onCancel: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = calculateProgress(progress),
        animationSpec = tween(durationMillis = 300, easing = LinearEasing),
        label = "obfuscation_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    Popup(
        alignment = Alignment.Center,
        onDismissRequest = {},
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                tonalElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(Res.string.cfg_obfuscate_processing_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (progress.totalDexCount > 1) {
                            Text(
                                text = stringResource(
                                    Res.string.cfg_obfuscate_dex_progress,
                                    progress.dexIndex + 1,
                                    progress.totalDexCount
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(16.dp))

                    PhaseIndicator(progress.phase, shimmerAlpha)

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(modifier = Modifier.height(68.dp).fillMaxWidth()) {
                        if (progress.currentClassName.isNotEmpty()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = stringResource(Res.string.cfg_obfuscate_current_class),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Code,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = progress.currentClassName.replace('/', '.'),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (progress.totalCount > 0) {
                                            Text(
                                                text = "${progress.currentIndex}/${progress.totalCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (progress.dexName.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.cfg_obfuscate_dex_file, progress.dexName),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    var showCancelConfirm by remember { mutableStateOf(false) }

                    if (showCancelConfirm) {
                        AlertDialog(
                            onDismissRequest = { showCancelConfirm = false },
                            title = { Text(stringResource(Res.string.cfg_obfuscate_cancel_confirm_title)) },
                            text = { Text(stringResource(Res.string.cfg_obfuscate_cancel_confirm_msg)) },
                            confirmButton = {
                                TextButton(onClick = {
                                    showCancelConfirm = false
                                    onCancel()
                                }) {
                                    Text(stringResource(Res.string.confirm))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showCancelConfirm = false }) {
                                    Text(stringResource(Res.string.cancel))
                                }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showCancelConfirm = true }) {
                            Text(
                                text = stringResource(Res.string.cfg_obfuscate_cancel),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseIndicator(phase: ObfuscationPhase, shimmerAlpha: Float) {
    val (icon, label, isActive) = when (phase) {
        ObfuscationPhase.LOADING_DEX -> Triple(Icons.Default.Memory, Res.string.cfg_obfuscate_phase_loading, true)
        ObfuscationPhase.DISASSEMBLING -> Triple(Icons.Default.Code, Res.string.cfg_obfuscate_phase_disassembling, true)
        ObfuscationPhase.TRANSFORMING -> Triple(Icons.Default.AutoAwesome, Res.string.cfg_obfuscate_phase_transforming, true)
        ObfuscationPhase.WRITING_SMALI -> Triple(Icons.Default.Build, Res.string.cfg_obfuscate_phase_writing, true)
        ObfuscationPhase.ASSEMBLING_DEX -> Triple(Icons.Default.Settings, Res.string.cfg_obfuscate_phase_assembling, true)
        ObfuscationPhase.COMPLETED -> Triple(Icons.Default.CheckCircle, Res.string.cfg_obfuscate_phase_completed, false)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(24.dp)) {
            if (isActive) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = shimmerAlpha)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        AnimatedContent(
            targetState = label,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "phase_label"
        ) { targetLabel ->
            Text(
                text = stringResource(targetLabel),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun calculateProgress(progress: ObfuscationProgress): Float {
    val totalDex = if (progress.totalDexCount > 0) progress.totalDexCount else 1
    val dexBase = progress.dexIndex.toFloat() / totalDex

    return when (progress.phase) {
        ObfuscationPhase.LOADING_DEX -> dexBase
        ObfuscationPhase.DISASSEMBLING,
        ObfuscationPhase.TRANSFORMING,
        ObfuscationPhase.WRITING_SMALI -> {
            if (progress.totalCount > 0) {
                dexBase + (progress.currentIndex.toFloat() / progress.totalCount) / totalDex
            } else dexBase
        }
        ObfuscationPhase.ASSEMBLING_DEX -> dexBase + 0.95f / totalDex
        ObfuscationPhase.COMPLETED -> 1f
    }.coerceIn(0f, 1f)
}