package zhiqiu.app.fileobservers.ui.screen.lan.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import org.jetbrains.compose.resources.stringResource
import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.lan_debug_info
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import zhiqiu.app.fileobservers.ui.screen.lan.model.DiscoveryLog
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import zhiqiu.app.fileobservers.ui.screen.lan.model.LogCategory
import zhiqiu.app.fileobservers.ui.screen.lan.model.NetworkDebugInfo

private fun formatTimestamp(timestamp: Long): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    return "%02d:%02d:%02d.%03d".format(
        cal.get(java.util.Calendar.HOUR_OF_DAY),
        cal.get(java.util.Calendar.MINUTE),
        cal.get(java.util.Calendar.SECOND),
        cal.get(java.util.Calendar.MILLISECOND)
    )
}

private fun getSolutionSuggestion(info: NetworkDebugInfo): String {
    val suggestions = mutableListOf<String>()
    
    if (info.localIp.isBlank()) {
        suggestions.add("1. 检查WiFi是否已连接")
        suggestions.add("2. 尝试重新连接WiFi网络")
    }
    
    if (!info.httpServerRunning) {
        suggestions.add("1. 重启应用")
        suggestions.add("2. 检查端口53417是否被其他应用占用")
    }
    
    if (!info.multicastLockAcquired) {
        suggestions.add("1. 确保应用有WiFi权限")
        suggestions.add("2. 检查AndroidManifest.xml中的权限声明")
    }
    
    if (info.broadcastAddress.isBlank() || info.broadcastAddress == "unknown") {
        suggestions.add("1. 检查路由器是否开启了AP隔离")
        suggestions.add("2. 确保所有设备在同一局域网")
    }
    
    if (suggestions.isEmpty()) {
        suggestions.add("1. 检查路由器是否开启了AP隔离（最常见原因）")
        suggestions.add("2. 确保所有设备连接同一WiFi网络")
        suggestions.add("3. 检查防火墙是否阻止了端口53417")
        suggestions.add("4. 尝试重启路由器")
    }
    
    return suggestions.joinToString("\n")
}

@Composable
fun LanDebugSection(
    networkDebugInfo: NetworkDebugInfo,
    discoveryPhase: LanDiscoveryPhase,
    deviceCount: Int,
    debugLogs: List<DiscoveryLog>,
    errorLogs: List<DiscoveryLog>,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.lan_debug_info),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "折叠" else "展开",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "本机IP: ${networkDebugInfo.localIp.ifBlank { "未获取" }} | UDP: ${networkDebugInfo.udpPort} | HTTP: ${networkDebugInfo.httpPort}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    
                    Text(
                        text = "网络接口: ${networkDebugInfo.networkInterfaceName.ifBlank { "未知" }} | 广播: ${networkDebugInfo.broadcastAddress.ifBlank { "未知" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    
                    Text(
                        text = "HTTP服务: ${if (networkDebugInfo.httpServerRunning) "运行中" else "未运行"} | 组播锁: ${if (networkDebugInfo.multicastLockAcquired) "已获取" else "未获取"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "阶段: ${discoveryPhase.name} | 已发现: $deviceCount | 扫描轮次: ${networkDebugInfo.scanRound}",
                        style = MaterialTheme.typography.bodySmall,
                        color = when (discoveryPhase) {
                            LanDiscoveryPhase.Failed -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(Modifier.height(8.dp))

                    if (networkDebugInfo.lastError.isNotBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "错误提示",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = networkDebugInfo.lastError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "解决建议:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = getSolutionSuggestion(networkDebugInfo),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (debugLogs.isNotEmpty()) {
                        Text(
                            text = "最近日志 (${debugLogs.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            debugLogs.takeLast(10).forEach { log ->
                                DebugLogItem(log)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    if (errorLogs.isNotEmpty()) {
                        Text(
                            text = "最近错误 (${errorLogs.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(4.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            errorLogs.takeLast(5).forEach { error ->
                                DebugErrorItem(error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugLogItem(log: DiscoveryLog) {
    val categoryColor = when (log.category) {
        LogCategory.UDP -> Color(0xFF9C27B0)
        LogCategory.HTTP -> Color(0xFF00BCD4)
        LogCategory.PAIR -> Color(0xFF4CAF50)
        LogCategory.ERROR -> Color(0xFFF44336)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = formatTimestamp(log.timestamp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            fontSize = 10.sp,
            maxLines = 1
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "[${log.category.name}]",
            style = MaterialTheme.typography.labelSmall,
            color = categoryColor,
            fontSize = 10.sp,
            maxLines = 1
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = log.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DebugErrorItem(error: DiscoveryLog) {
    var expanded by mutableStateOf(false)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTimestamp(error.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f),
                fontSize = 10.sp
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = error.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontSize = 11.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            if (error.details.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    error.details.forEach { (key, value) ->
                        Text(
                            text = "$key: $value",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
