package io.github.violetfreesia.frpc.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import io.github.violetfreesia.frpc.model.CertBundleStatus
import io.github.violetfreesia.frpc.model.FrpcConfig
import io.github.violetfreesia.frpc.model.FrpcStatus
import io.github.violetfreesia.frpc.ui.components.PulsingStatusDot
import io.github.violetfreesia.frpc.ui.components.StatusPill
import io.github.violetfreesia.frpc.ui.theme.LocalFrpcTokens

@Composable
fun StatusLogsScreen(
    status: FrpcStatus,
    frpcVersion: String?,
    lastError: String?,
    config: FrpcConfig,
    certStatus: CertBundleStatus,
    logs: List<String>,
    onStart: () -> Unit,
    onRestart: () -> Unit,
    onStop: () -> Unit,
    onClearLogs: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showSearch by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val filteredLogs = remember(logs, filterQuery) {
        if (filterQuery.isBlank()) logs
        else logs.filter { it.contains(filterQuery, ignoreCase = true) }
    }

    val isAtBottom by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            filteredLogs.isEmpty() || lastVisible >= filteredLogs.lastIndex - 2
        }
    }

    LaunchedEffect(filteredLogs.size) {
        if (filteredLogs.isNotEmpty() && isAtBottom) {
            listState.animateScrollToItem(filteredLogs.lastIndex)
        }
    }

    val isRunning = status == FrpcStatus.RUNNING || status == FrpcStatus.STARTING
    val statusColor by animateColorAsState(
        targetValue = when (status) {
            FrpcStatus.RUNNING -> tokens.emerald
            FrpcStatus.STARTING -> tokens.amber
            FrpcStatus.ERROR -> tokens.rose
            FrpcStatus.STOPPED -> tokens.textMuted
        },
        animationSpec = tween(350),
        label = "heroStatusColor",
    )
    val statusTitle = when (status) {
        FrpcStatus.RUNNING -> "隧道已连接"
        FrpcStatus.STARTING -> "正在握手连接..."
        FrpcStatus.ERROR -> "连接异常退出"
        FrpcStatus.STOPPED -> "隧道未运行"
    }

    val mtlsReady = config.tls.enable && certStatus.isMtlsReady
    val activeVisitors = config.visitors.count { it.enabled }
    val activeProxies = config.proxies.count { it.enabled }
    val certRemain = certStatus.clientCert.remainingDays?.let { "${it}天" } ?: "未导入"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero 状态与控制卡
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = tokens.cardBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (isRunning) statusColor.copy(alpha = 0.35f) else tokens.cardBorder,
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                statusColor.copy(alpha = if (tokens.isDark) 0.11f else 0.07f),
                                Color.Transparent,
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PulsingStatusDot(
                                color = statusColor,
                                pulsing = isRunning,
                                size = 10.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = statusTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tokens.textPrimary,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (config.serverAddr.isNotBlank()) "${config.serverAddr}:${config.serverPort}" else "未配置服务端地址",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = tokens.textSecondary,
                                )
                            }
                        }

                        StatusPill(
                            text = when {
                                mtlsReady -> "mTLS 双向"
                                config.tls.enable -> "单向 TLS"
                                else -> "明文"
                            },
                            color = if (mtlsReady) tokens.emerald else if (config.tls.enable) tokens.accent else tokens.amber,
                            backgroundColor = if (mtlsReady) tokens.emeraldSoft else if (config.tls.enable) tokens.accentSoft else tokens.amberSoft,
                            icon = Icons.Rounded.Shield,
                        )
                    }

                    if (!lastError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.roseSoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = lastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.rose,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    // 三列紧凑微指标
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.cardElevated,
                        border = BorderStroke(0.6.dp, tokens.subtleDivider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MiniMetric(
                                label = "核心版本",
                                value = "v${frpcVersion ?: "0.72.1"}",
                                modifier = Modifier.weight(1f),
                            )
                            VerticalHairline()
                            MiniMetric(
                                label = "启用规则",
                                value = "$activeVisitors 访 · $activeProxies 代",
                                modifier = Modifier.weight(1.2f),
                            )
                            VerticalHairline()
                            MiniMetric(
                                label = "证书有效",
                                value = certRemain,
                                valueColor = if (certStatus.isMtlsReady) tokens.emerald else tokens.textMuted,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // 主控制按钮（带平滑切换动画与触觉反馈）
                    AnimatedContent(
                        targetState = isRunning,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "actionButtons",
                    ) { running ->
                        if (!running) {
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStart()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("启动隧道", fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onStop()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = tokens.rose),
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("停止", fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRestart()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tokens.cardBorder),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("重启", fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // IDE 终端风实时日志卡片
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = tokens.terminalBg,
            border = BorderStroke(0.8.dp, tokens.terminalBorder),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 终端顶栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.terminalHeader)
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = Color(0xFF38BDF8),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "frpc.log",
                            color = Color(0xFFE2E8F0),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0x1EFFFFFF),
                        ) {
                            Text(
                                text = "${filteredLogs.size}",
                                color = Color(0xFF94A3B8),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                showSearch = !showSearch
                                if (!showSearch) filterQuery = ""
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "搜索日志",
                                tint = if (showSearch || filterQuery.isNotBlank()) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (filteredLogs.isNotEmpty()) {
                                    clipboard.setText(AnnotatedString(filteredLogs.joinToString("\n")))
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNotify("已复制 ${filteredLogs.size} 行日志")
                                }
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "复制日志",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                onClearLogs()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "清空日志",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                // 折叠搜索栏
                AnimatedVisibility(
                    visible = showSearch,
                    enter = expandVertically(tween(180)) + fadeIn(),
                    exit = shrinkVertically(tween(150)) + fadeOut(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF101827))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color(0xFFF1F5F9),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.5.sp,
                            ),
                            cursorBrush = SolidColor(Color(0xFF38BDF8)),
                            decorationBox = { inner ->
                                if (filterQuery.isEmpty()) {
                                    Text(
                                        "筛选关键词（如 login / error / xtcp）",
                                        color = Color(0xFF64748B),
                                        fontSize = 12.sp,
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                HorizontalDivider(color = tokens.terminalBorder, thickness = 0.6.dp)

                // 日志主体
                Box(modifier = Modifier.fillMaxSize()) {
                    if (filteredLogs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (logs.isEmpty()) "等待输出 · 点击上方「启动隧道」" else "没有匹配的日志行",
                                color = Color(0xFF64748B),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            items(filteredLogs) { line ->
                                val lineColor = when {
                                    line.contains("[E]") || line.contains("ERROR", ignoreCase = true) || line.contains("error:") -> Color(0xFFF87171)
                                    line.contains("[W]") || line.contains("warn", ignoreCase = true) -> Color(0xFFFBBF24)
                                    line.contains("success", ignoreCase = true) -> Color(0xFF34D399)
                                    line.contains("[app]") -> Color(0xFF38BDF8)
                                    else -> Color(0xFFCBD5E1)
                                }
                                Text(
                                    text = line,
                                    color = lineColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.2.sp,
                                    lineHeight = 16.5.sp,
                                )
                            }
                        }

                        // 滚回底部浮动小胶囊
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !isAtBottom,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp),
                        ) {
                            Surface(
                                onClick = {
                                    scope.launch {
                                        if (filteredLogs.isNotEmpty()) {
                                            listState.animateScrollToItem(filteredLogs.lastIndex)
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = Color(0xCC1E293B),
                                border = BorderStroke(0.6.dp, Color(0x4438BDF8)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "回到底部",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = LocalFrpcTokens.current.textPrimary,
) {
    val tokens = LocalFrpcTokens.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}

@Composable
private fun VerticalHairline() {
    Box(
        modifier = Modifier
            .width(0.8.dp)
            .height(26.dp)
            .background(LocalFrpcTokens.current.subtleDivider)
    )
}
