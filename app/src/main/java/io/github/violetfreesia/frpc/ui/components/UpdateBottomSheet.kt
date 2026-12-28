package io.github.violetfreesia.frpc.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.violetfreesia.frpc.BuildConfig
import io.github.violetfreesia.frpc.data.ReleaseInfo
import io.github.violetfreesia.frpc.ui.theme.LocalFrpcTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateBottomSheet(
    currentFrpVersion: String?,
    checking: Boolean,
    releaseInfo: ReleaseInfo?,
    errorMessage: String?,
    downloadProgress: Float?,
    repoUrl: String,
    onCheckAgain: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalFrpcTokens.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val localFrp = currentFrpVersion?.takeIf { it.isNotBlank() } ?: BuildConfig.BUNDLED_FRP_VERSION

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.cardBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "应用与内核更新",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                    )
                }
                if (releaseInfo != null) {
                    StatusPill(
                        text = if (releaseInfo.hasUpdate) "有新版本" else "已是最新",
                        color = if (releaseInfo.hasUpdate) tokens.emerald else tokens.textSecondary,
                        backgroundColor = if (releaseInfo.hasUpdate) tokens.emeraldSoft else tokens.cardElevated,
                        icon = if (releaseInfo.hasUpdate) Icons.Rounded.Download else Icons.Rounded.CheckCircle,
                    )
                }
            }

            // 当前版本信息
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.cardElevated,
                border = BorderStroke(0.6.dp, tokens.subtleDivider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    InfoPairRow("当前应用版本", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    InfoPairRow("当前 frpc 内核", "v$localFrp")
                    InfoPairRow("更新仓库", BuildConfig.GITHUB_REPO)
                }
            }

            when {
                checking -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = tokens.accent,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "正在查询 GitHub Releases...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                        )
                    }
                }
                errorMessage != null -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.roseSoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.rose,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                releaseInfo != null -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.cardElevated,
                        border = BorderStroke(
                            0.8.dp,
                            if (releaseInfo.hasUpdate) tokens.emerald.copy(alpha = 0.4f) else tokens.subtleDivider,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = releaseInfo.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary,
                                )
                                if (releaseInfo.publishedAt.isNotBlank()) {
                                    Text(
                                        text = releaseInfo.publishedAt,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = tokens.textMuted,
                                    )
                                }
                            }

                            val meta = buildString {
                                releaseInfo.remoteFrpVersion?.let { append("内置 frpc v$it") }
                                if (releaseInfo.apkSize > 0) {
                                    if (isNotEmpty()) append("  ·  ")
                                    append(String.format("%.1f MB", releaseInfo.apkSize / (1024.0 * 1024.0)))
                                }
                            }
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = tokens.accent,
                                )
                            }

                            if (releaseInfo.notes.isNotBlank()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    Text(
                                        text = releaseInfo.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (downloadProgress != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("正在下载 APK...", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        Text(
                            text = "${(downloadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = tokens.accent,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = tokens.accent,
                    )
                }
            }

            // 底部按钮行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { openUrl(releaseInfo?.htmlUrl ?: "$repoUrl/releases") },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.8.dp, tokens.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("GitHub")
                }

                if (releaseInfo?.apkUrl != null && releaseInfo.hasUpdate) {
                    Button(
                        onClick = onDownloadAndInstall,
                        enabled = downloadProgress == null,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.emerald),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(46.dp),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (downloadProgress != null) "下载中..." else "下载并安装", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Button(
                        onClick = onCheckAgain,
                        enabled = !checking,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(46.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("重新检查", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun InfoPairRow(label: String, value: String) {
    val tokens = LocalFrpcTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.textMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = tokens.textPrimary,
        )
    }
}
