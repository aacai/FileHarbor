package zhiqiu.app.fileobservers.ui.screen.lan.components
import zhiqiu.applewidgets.kmp.oink.theme.OinkTheme
import androidx.compose.foundation.text.BasicText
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
import zhiqiu.app.fileobservers.ui.m3.Card
import zhiqiu.app.fileobservers.ui.m3.CardDefaults
import zhiqiu.app.fileobservers.ui.m3.Icon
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
import zhiqiu.app.fileobservers.core.util.formatHmsMilli
import zhiqiu.app.fileobservers.ui.screen.lan.model.DiscoveryLog
import zhiqiu.app.fileobservers.ui.screen.lan.model.LanDiscoveryPhase
import zhiqiu.app.fileobservers.ui.screen.lan.model.LogCategory
import zhiqiu.app.fileobservers.ui.screen.lan.model.NetworkDebugInfo

private fun formatTimestamp(timestamp: Long): String = timestamp.formatHmsMilli()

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
            containerColor = OinkTheme.colors.well.copy(alpha = 0.4f)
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
                    tint = OinkTheme.colors.text2,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                BasicText(
                    text = stringResource(Res.string.lan_debug_info),
                    style = OinkTheme.textStyles.label.copy(fontWeight = FontWeight.Medium).copy(color = OinkTheme.colors.text2)
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "折叠" else "展开",
                    tint = OinkTheme.colors.text2,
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
                    BasicText(
                        text = "本机IP: ${networkDebugInfo.localIp.ifBlank { "未获取" }} | UDP: ${networkDebugInfo.udpPort} | HTTP: ${networkDebugInfo.httpPort}",
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                    Spacer(Modifier.height(4.dp))
                    
                    BasicText(
                        text = "网络接口: ${networkDebugInfo.networkInterfaceName.ifBlank { "未知" }} | 广播: ${networkDebugInfo.broadcastAddress.ifBlank { "未知" }}",
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                    Spacer(Modifier.height(4.dp))
                    
                    BasicText(
                        text = "HTTP服务: ${if (networkDebugInfo.httpServerRunning) "运行中" else "未运行"} | 组播锁: ${if (networkDebugInfo.multicastLockAcquired) "已获取" else "未获取"}",
                        style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text2)
                    )
                    Spacer(Modifier.height(8.dp))

                    BasicText(
                        text = "阶段: ${discoveryPhase.name} | 已发现: $deviceCount | 扫描轮次: ${networkDebugInfo.scanRound}",
                        style = OinkTheme.textStyles.caption.copy(color = when (discoveryPhase) {
                            LanDiscoveryPhase.Failed -> OinkTheme.colors.danger
                            else -> OinkTheme.colors.text2
                        })
                    )
                    Spacer(Modifier.height(8.dp))

                    if (networkDebugInfo.lastError.isNotBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = OinkTheme.colors.dangerSoft.copy(alpha = 0.3f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                BasicText(
                                    text = "错误提示",
                                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                                )
                                Spacer(Modifier.height(4.dp))
                                BasicText(
                                    text = networkDebugInfo.lastError,
                                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.dangerText)
                                )
                                Spacer(Modifier.height(8.dp))
                                BasicText(
                                    text = "解决建议:",
                                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
                                )
                                Spacer(Modifier.height(4.dp))
                                BasicText(
                                    text = getSolutionSuggestion(networkDebugInfo),
                                    style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.dangerText)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (debugLogs.isNotEmpty()) {
                        BasicText(
                            text = "最近日志 (${debugLogs.size})",
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text)
                        )
                        Spacer(Modifier.height(4.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(OinkTheme.colors.well.copy(alpha = 0.3f))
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
                        BasicText(
                            text = "最近错误 (${errorLogs.size})",
                            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.danger)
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
        BasicText(
            text = formatTimestamp(log.timestamp),
            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.text2.copy(alpha = 0.7f), fontSize = 10.sp),
            maxLines = 1
        )
        Spacer(Modifier.width(4.dp))
        BasicText(
            text = "[${log.category.name}]",
            style = OinkTheme.textStyles.micro.copy(color = categoryColor, fontSize = 10.sp),
            maxLines = 1
        )
        Spacer(Modifier.width(4.dp))
        BasicText(
            text = log.message,
            modifier = Modifier.weight(1f),
            style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.text, fontSize = 11.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
            .background(OinkTheme.colors.dangerSoft.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = formatTimestamp(error.timestamp),
                style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.dangerText.copy(alpha = 0.7f), fontSize = 10.sp)
            )
            Spacer(Modifier.width(6.dp))
            BasicText(
                text = error.message,
                modifier = Modifier.weight(1f),
                style = OinkTheme.textStyles.caption.copy(color = OinkTheme.colors.dangerText, fontSize = 11.sp),
                maxLines = if (expanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = OinkTheme.colors.dangerText.copy(alpha = 0.6f),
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
                        BasicText(
                            text = "$key: $value",
                            style = OinkTheme.textStyles.micro.copy(color = OinkTheme.colors.dangerText.copy(alpha = 0.8f), fontSize = 10.sp)
                        )
                    }
                }
            }
        }
    }
}
