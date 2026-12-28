package io.github.violetfreesia.frpc.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.violetfreesia.frpc.data.CertRepository
import io.github.violetfreesia.frpc.model.CertBundleStatus
import io.github.violetfreesia.frpc.model.CertSlotInfo
import io.github.violetfreesia.frpc.model.FrpcConfig
import io.github.violetfreesia.frpc.ui.components.FloatingUnsavedBar
import io.github.violetfreesia.frpc.ui.components.SectionTitle
import io.github.violetfreesia.frpc.ui.components.StatusPill
import io.github.violetfreesia.frpc.ui.components.SurfaceCard
import io.github.violetfreesia.frpc.ui.theme.LocalFrpcTokens

@Composable
fun ServerMtlsScreen(
    config: FrpcConfig,
    isDirty: Boolean,
    saving: Boolean,
    certStatus: CertBundleStatus,
    onUpdate: ((FrpcConfig) -> FrpcConfig) -> Unit,
    onSave: (Boolean) -> Unit,
    onDiscard: () -> Unit,
    onImportZip: (Uri) -> Unit,
    onImportSingle: (CertRepository.CertSlot, Uri) -> Unit,
    onClearCerts: () -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    val haptics = LocalHapticFeedback.current
    var showToken by remember { mutableStateOf(false) }
    var pendingSlot by remember { mutableStateOf<CertRepository.CertSlot?>(null) }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportZip(uri)
    }
    val singlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val slot = pendingSlot
        if (uri != null && slot != null) {
            onImportSingle(slot, uri)
        }
        pendingSlot = null
    }

    val fieldShape = RoundedCornerShape(12.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 卡片 1：服务端连接
            SurfaceCard {
                SectionTitle(
                    icon = Icons.Rounded.Dns,
                    title = "服务端连接",
                    subtitle = "frps 控制通道地址、鉴权与网络参数",
                    tint = tokens.accent,
                )

                OutlinedTextField(
                    value = config.serverAddr,
                    onValueChange = { v -> onUpdate { it.copy(serverAddr = v) } },
                    label = { Text("服务端地址") },
                    placeholder = { Text("frp.example.com") },
                    singleLine = true,
                    shape = fieldShape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = if (config.serverPort == 0) "" else config.serverPort.toString(),
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }
                            val port = digits.toIntOrNull()?.coerceAtMost(65535) ?: 0
                            onUpdate { it.copy(serverPort = port) }
                        },
                        label = { Text("端口") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = fieldShape,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = config.dnsServer,
                        onValueChange = { v -> onUpdate { it.copy(dnsServer = v) } },
                        label = { Text("DNS 服务器") },
                        placeholder = { Text("223.5.5.5") },
                        singleLine = true,
                        shape = fieldShape,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.weight(1.45f),
                    )
                }

                OutlinedTextField(
                    value = config.authToken,
                    onValueChange = { v -> onUpdate { it.copy(authToken = v) } },
                    label = { Text("鉴权 Token (auth.token)") },
                    singleLine = true,
                    shape = fieldShape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "显示/隐藏 Token",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = config.natHoleStunServer,
                    onValueChange = { v -> onUpdate { it.copy(natHoleStunServer = v) } },
                    label = { Text("XTCP STUN 服务器") },
                    singleLine = true,
                    shape = fieldShape,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )

                HorizontalDivider(color = tokens.subtleDivider, thickness = 0.8.dp)

                SettingToggleRow(
                    title = "开机自动启动隧道",
                    subtitle = "重启手机后自动拉起前台 frpc 服务",
                    checked = config.autoStartOnBoot,
                    onCheckedChange = { v ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdate { it.copy(autoStartOnBoot = v) }
                    },
                )
            }

            // 卡片 2：mTLS 证书中心
            SurfaceCard {
                SectionTitle(
                    icon = Icons.Rounded.Shield,
                    title = "mTLS 双向认证",
                    subtitle = "私有目录加密存放（0600），免存储权限",
                    tint = if (certStatus.isMtlsReady) tokens.emerald else tokens.amber,
                    trailing = {
                        Switch(
                            checked = config.tls.enable,
                            onCheckedChange = { v ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate { it.copy(tls = it.tls.copy(enable = v)) }
                            },
                        )
                    },
                )

                AnimatedVisibility(
                    visible = config.tls.enable,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // 状态横幅
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (certStatus.isMtlsReady) tokens.emeraldSoft else tokens.amberSoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (certStatus.isMtlsReady) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                    tint = if (certStatus.isMtlsReady) tokens.emerald else tokens.amber,
                                )
                                Text(
                                    text = if (certStatus.isMtlsReady) {
                                        "3 份双向认证证书已就绪，可直接建立 mTLS 隧道"
                                    } else {
                                        "请导入 ca.crt、frpc.crt、frpc.key（支持一键 .zip 导入）"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (certStatus.isMtlsReady) tokens.emerald else tokens.amber,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = config.tls.serverName,
                            onValueChange = { v -> onUpdate { it.copy(tls = it.tls.copy(serverName = v)) } },
                            label = { Text("服务端证书域名（serverName / SNI）") },
                            placeholder = { Text("frp.example.com") },
                            singleLine = true,
                            shape = fieldShape,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // 一键 ZIP 导入按钮行
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    zipPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentSoft,
                                    contentColor = tokens.accent,
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            ) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("一键导入 .zip 证书包", fontWeight = FontWeight.SemiBold)
                            }

                            if (certStatus.ca.exists || certStatus.clientCert.exists || certStatus.clientKey.exists) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onClearCerts()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.8.dp, tokens.rose.copy(alpha = 0.4f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.height(44.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "清除证书",
                                        tint = tokens.rose,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // 三个证书槽位容器
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.cardElevated,
                            border = BorderStroke(0.6.dp, tokens.subtleDivider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                                CertSlotItem(
                                    title = "受信任 CA（ca.crt）",
                                    info = certStatus.ca,
                                    onPick = {
                                        pendingSlot = CertRepository.CertSlot.CA
                                        singlePicker.launch(arrayOf("*/*"))
                                    },
                                )
                                HorizontalDivider(color = tokens.subtleDivider, thickness = 0.6.dp)
                                CertSlotItem(
                                    title = "客户端证书（frpc.crt）",
                                    info = certStatus.clientCert,
                                    onPick = {
                                        pendingSlot = CertRepository.CertSlot.CLIENT_CERT
                                        singlePicker.launch(arrayOf("*/*"))
                                    },
                                )
                                HorizontalDivider(color = tokens.subtleDivider, thickness = 0.6.dp)
                                CertSlotItem(
                                    title = "客户端私钥（frpc.key）",
                                    info = certStatus.clientKey,
                                    onPick = {
                                        pendingSlot = CertRepository.CertSlot.CLIENT_KEY
                                        singlePicker.launch(arrayOf("*/*"))
                                    },
                                )
                            }
                        }

                        SettingToggleRow(
                            title = "禁用自定义 TLS 首字节",
                            subtitle = "disableCustomTLSFirstByte（标准 TLS 握手，建议保持开启）",
                            checked = config.tls.disableCustomTLSFirstByte,
                            onCheckedChange = { v ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate { it.copy(tls = it.tls.copy(disableCustomTLSFirstByte = v)) }
                            },
                        )
                    }
                }
            }

            // 无改动时提供一个轻量校验入口
            if (!isDirty) {
                OutlinedButton(
                    onClick = { onSave(false) },
                    enabled = !saving,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, tokens.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Text(if (saving) "正在执行 frpc verify..." else "执行 frpc verify 校验当前配置")
                }
            }

            Spacer(Modifier.height(if (isDirty) 84.dp else 16.dp))
        }

        // 底部丝滑悬浮未保存条
        FloatingUnsavedBar(
            visible = isDirty,
            saving = saving,
            onDiscard = onDiscard,
            onSave = { onSave(false) },
            onSaveAndRestart = { onSave(true) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CertSlotItem(
    title: String,
    info: CertSlotInfo,
    onPick: () -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 第一行：状态图标 + 标题 + 剩余天数胶囊 + 替换按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (info.exists) tokens.emeraldSoft else tokens.cardBorder.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (info.exists) Icons.Rounded.CheckCircle else Icons.Rounded.Key,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = if (info.exists) tokens.emerald else tokens.textMuted,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (info.exists && info.remainingDays != null) {
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        text = "${info.remainingDays}天",
                        color = if (info.remainingDays > 30) tokens.emerald else tokens.amber,
                        backgroundColor = if (info.remainingDays > 30) tokens.emeraldSoft else tokens.amberSoft,
                    )
                }
            }
            TextButton(
                onClick = onPick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (info.exists) "替换" else "导入",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        // 第二行：证书主题与到期时间（独占整行宽度，左对齐标题，彻底告别挤压）
        val detailText = if (info.exists) {
            buildString {
                if (info.subject.isNotBlank()) append(info.subject)
                if (info.notAfter.isNotBlank()) append("  ·  至 ${info.notAfter}")
            }.ifBlank { "${info.fileSize} B" }
        } else {
            "未导入"
        }
        Text(
            text = detailText,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = if (info.exists) tokens.textSecondary else tokens.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 38.dp, end = 4.dp),
        )
    }
}
