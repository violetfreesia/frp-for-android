package io.github.violetfreesia.frpc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.violetfreesia.frpc.R
import io.github.violetfreesia.frpc.model.ProxyRule
import io.github.violetfreesia.frpc.model.VisitorRule
import io.github.violetfreesia.frpc.ui.components.StatusPill
import io.github.violetfreesia.frpc.ui.theme.LocalFrpcTokens

@Composable
fun VisitorsScreen(
    visitors: List<VisitorRule>,
    onUpsert: (VisitorRule) -> Unit,
    onDelete: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    val haptics = LocalHapticFeedback.current
    var editing by remember { mutableStateOf<Pair<VisitorRule, Boolean>?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (visitors.isEmpty()) {
            EmptyRulesState(
                title = "暂无访问者规则",
                description = "通过 XTCP / STCP 访问者，可将家里 Windows 远程桌面（3389）或内网服务安全映射到手机本地端口。",
                actionLabel = "添加一条访问者规则",
                onAction = {
                    editing = VisitorRule(
                        name = "",
                        type = "xtcp",
                        serverName = "",
                        bindAddr = "127.0.0.1",
                        bindPort = 3389,
                    ) to false
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visitors, key = { it.id }) { item ->
                    val (badgeColor, badgeSoft) = protocolColors(item.type)
                    Surface(
                        onClick = { editing = item to true },
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.cardBg,
                        border = BorderStroke(0.8.dp, if (item.enabled) tokens.cardBorder else tokens.subtleDivider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    StatusPill(
                                        text = item.type.uppercase(),
                                        color = badgeColor,
                                        backgroundColor = badgeSoft,
                                    )
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (item.enabled) tokens.textPrimary else tokens.textMuted,
                                    )
                                }
                                Switch(
                                    checked = item.enabled,
                                    onCheckedChange = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggle(item.id, it)
                                    },
                                )
                            }

                            RouteFlowPill(
                                left = item.serverName,
                                right = "${item.bindAddr}:${item.bindPort}",
                                extra = if (item.keepTunnelOpen) "常开打洞" else null,
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                editing = VisitorRule(
                    name = "",
                    type = "xtcp",
                    serverName = "",
                    bindAddr = "127.0.0.1",
                    bindPort = 3389,
                ) to false
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = tokens.accent,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "添加访问者")
        }
    }

    editing?.let { (rule, isExisting) ->
        VisitorEditorSheet(
            initial = rule,
            isExisting = isExisting,
            onDismiss = { editing = null },
            onSave = {
                onUpsert(it)
                editing = null
            },
            onDelete = {
                onDelete(rule.id)
                editing = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitorEditorSheet(
    initial: VisitorRule,
    isExisting: Boolean,
    onDismiss: () -> Unit,
    onSave: (VisitorRule) -> Unit,
    onDelete: () -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shape = RoundedCornerShape(12.dp)

    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    var serverName by remember { mutableStateOf(initial.serverName) }
    var secretKey by remember { mutableStateOf(initial.secretKey) }
    var bindAddr by remember { mutableStateOf(initial.bindAddr) }
    var bindPort by remember { mutableStateOf(initial.bindPort.toString()) }
    var keepTunnelOpen by remember { mutableStateOf(initial.keepTunnelOpen) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.cardBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isExisting) "编辑访问者" else "新建访问者",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("xtcp", "stcp", "sudp").forEach { candidate ->
                    FilterChip(
                        selected = type == candidate,
                        onClick = { type = candidate },
                        label = { Text(candidate.uppercase(), fontFamily = FontFamily.Monospace) },
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("规则名称") },
                singleLine = true,
                shape = shape,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = serverName,
                onValueChange = { serverName = it },
                label = { Text("目标代理名 (serverName)") },
                placeholder = { Text("例如 my-rdp") },
                singleLine = true,
                shape = shape,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = secretKey,
                onValueChange = { secretKey = it },
                label = { Text("共享密钥 (secretKey)") },
                singleLine = true,
                shape = shape,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = bindAddr,
                    onValueChange = { bindAddr = it },
                    label = { Text("本地监听 IP") },
                    singleLine = true,
                    shape = shape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = bindPort,
                    onValueChange = { bindPort = it.filter { c -> c.isDigit() } },
                    label = { Text("本地端口") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = shape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("保持打洞通道常开", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("keepTunnelOpen · 减少首次连接延迟", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
                Switch(checked = keepTunnelOpen, onCheckedChange = { keepTunnelOpen = it })
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isExisting) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, tokens.rose.copy(alpha = 0.45f)),
                        modifier = Modifier.height(46.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = tokens.rose)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                type = type,
                                serverName = serverName.trim(),
                                secretKey = secretKey,
                                bindAddr = bindAddr.trim().ifEmpty { "127.0.0.1" },
                                bindPort = bindPort.toIntOrNull() ?: 3389,
                                keepTunnelOpen = keepTunnelOpen,
                            )
                        )
                    },
                    enabled = name.isNotBlank() && serverName.isNotBlank() && (bindPort.toIntOrNull() in 1..65535),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                ) {
                    Text("保存并生效", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ProxiesScreen(
    proxies: List<ProxyRule>,
    onUpsert: (ProxyRule) -> Unit,
    onDelete: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    val haptics = LocalHapticFeedback.current
    var editing by remember { mutableStateOf<Pair<ProxyRule, Boolean>?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (proxies.isEmpty()) {
            EmptyRulesState(
                title = "暂无代理规则",
                description = "如需将手机本地端口（如 Termux SSH、调试 HTTP 服务）安全穿透到服务端，可点此添加。",
                actionLabel = "新建一条代理规则",
                onAction = { editing = ProxyRule() to false },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(proxies, key = { it.id }) { item ->
                    val (badgeColor, badgeSoft) = protocolColors(item.type)
                    val target = when {
                        item.remotePort != null -> "远端 :${item.remotePort}"
                        item.customDomain.isNotBlank() -> item.customDomain
                        else -> "私密通道"
                    }
                    Surface(
                        onClick = { editing = item to true },
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.cardBg,
                        border = BorderStroke(0.8.dp, if (item.enabled) tokens.cardBorder else tokens.subtleDivider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    StatusPill(
                                        text = item.type.uppercase(),
                                        color = badgeColor,
                                        backgroundColor = badgeSoft,
                                    )
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (item.enabled) tokens.textPrimary else tokens.textMuted,
                                    )
                                }
                                Switch(
                                    checked = item.enabled,
                                    onCheckedChange = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggle(item.id, it)
                                    },
                                )
                            }

                            RouteFlowPill(
                                left = "${item.localIp}:${item.localPort}",
                                right = target,
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                editing = ProxyRule() to false
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = tokens.accent,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "添加代理")
        }
    }

    editing?.let { (rule, isExisting) ->
        ProxyEditorSheet(
            initial = rule,
            isExisting = isExisting,
            onDismiss = { editing = null },
            onSave = {
                onUpsert(it)
                editing = null
            },
            onDelete = {
                onDelete(rule.id)
                editing = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProxyEditorSheet(
    initial: ProxyRule,
    isExisting: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProxyRule) -> Unit,
    onDelete: () -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shape = RoundedCornerShape(12.dp)

    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    var localIp by remember { mutableStateOf(initial.localIp) }
    var localPort by remember { mutableStateOf(initial.localPort.toString()) }
    var remotePort by remember { mutableStateOf(initial.remotePort?.toString() ?: "") }
    var customDomain by remember { mutableStateOf(initial.customDomain) }
    var secretKey by remember { mutableStateOf(initial.secretKey) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.cardBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isExisting) "编辑代理" else "新建代理",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("tcp", "udp", "stcp", "xtcp").forEach { candidate ->
                    FilterChip(
                        selected = type == candidate,
                        onClick = { type = candidate },
                        label = { Text(candidate.uppercase(), fontFamily = FontFamily.Monospace) },
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("代理名称") },
                singleLine = true,
                shape = shape,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = localIp,
                    onValueChange = { localIp = it },
                    label = { Text("本地 IP") },
                    singleLine = true,
                    shape = shape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = localPort,
                    onValueChange = { localPort = it.filter { c -> c.isDigit() } },
                    label = { Text("本地端口") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = shape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.weight(1f),
                )
            }
            if (type == "tcp" || type == "udp") {
                OutlinedTextField(
                    value = remotePort,
                    onValueChange = { remotePort = it.filter { c -> c.isDigit() } },
                    label = { Text("远端端口 (remotePort)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = shape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (type == "stcp" || type == "xtcp") {
                OutlinedTextField(
                    value = secretKey,
                    onValueChange = { secretKey = it },
                    label = { Text("共享密钥 (secretKey)") },
                    singleLine = true,
                    shape = shape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (type == "http" || type == "https") {
                OutlinedTextField(
                    value = customDomain,
                    onValueChange = { customDomain = it },
                    label = { Text("自定义域名（逗号分隔）") },
                    singleLine = true,
                    shape = shape,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isExisting) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, tokens.rose.copy(alpha = 0.45f)),
                        modifier = Modifier.height(46.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = tokens.rose)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                type = type,
                                localIp = localIp.trim().ifEmpty { "127.0.0.1" },
                                localPort = localPort.toIntOrNull() ?: 8080,
                                remotePort = remotePort.toIntOrNull(),
                                customDomain = customDomain.trim(),
                                secretKey = secretKey,
                            )
                        )
                    },
                    enabled = name.isNotBlank() && (localPort.toIntOrNull() in 1..65535),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                ) {
                    Text("保存并生效", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RouteFlowPill(
    left: String,
    right: String,
    extra: String? = null,
) {
    val tokens = LocalFrpcTokens.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tokens.cardElevated,
        border = BorderStroke(0.6.dp, tokens.subtleDivider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = left,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textPrimary,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = tokens.textMuted,
                )
                Text(
                    text = right,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = tokens.accent,
                )
            }
            if (extra != null) {
                Text(
                    text = extra,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted,
                )
            }
        }
    }
}

@Composable
private fun EmptyRulesState(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = tokens.cardBg,
            border = BorderStroke(0.8.dp, tokens.cardBorder),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_brand_gopher),
                contentDescription = null,
                modifier = Modifier
                    .padding(14.dp)
                    .size(56.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onAction,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(actionLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun protocolColors(type: String): Pair<Color, Color> {
    val tokens = LocalFrpcTokens.current
    return when (type.lowercase()) {
        "xtcp" -> tokens.amber to tokens.amberSoft
        "stcp", "sudp" -> tokens.indigo to tokens.indigoSoft
        "udp" -> tokens.emerald to tokens.emeraldSoft
        else -> tokens.accent to tokens.accentSoft
    }
}
