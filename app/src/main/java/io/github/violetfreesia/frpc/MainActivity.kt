package io.github.violetfreesia.frpc

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import io.github.violetfreesia.frpc.ui.FrpcViewModel
import io.github.violetfreesia.frpc.ui.components.TomlPreviewDialog
import io.github.violetfreesia.frpc.ui.components.UpdateBottomSheet
import io.github.violetfreesia.frpc.ui.screens.ProxiesScreen
import io.github.violetfreesia.frpc.ui.screens.ServerMtlsScreen
import io.github.violetfreesia.frpc.ui.screens.StatusLogsScreen
import io.github.violetfreesia.frpc.ui.screens.VisitorsScreen
import io.github.violetfreesia.frpc.ui.theme.AndroidFrpcTheme
import io.github.violetfreesia.frpc.ui.theme.LocalFrpcTokens

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: FrpcViewModel

    private val requestNotificationPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel = FrpcViewModel(application as FrpcApplication)
        maybeRequestNotificationPermission()

        setContent {
            AndroidFrpcTheme {
                FrpcMainApp(viewModel)
            }
        }
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

private data class NavTab(
    val index: Int,
    val label: String,
    val title: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
)

@Composable
private fun FrpcMainApp(viewModel: FrpcViewModel) {
    val tokens = LocalFrpcTokens.current
    val haptics = LocalHapticFeedback.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showTomlDialog by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }

    val draftConfig by viewModel.draftConfig.collectAsState()
    val savedConfig by viewModel.savedConfig.collectAsState()
    val certStatus by viewModel.certStatus.collectAsState()
    val saving by viewModel.saving.collectAsState()
    val status by viewModel.status.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val frpcVersion by viewModel.frpcVersion.collectAsState()
    val lastError by viewModel.lastError.collectAsState()
    val checkingUpdate by viewModel.checkingUpdate.collectAsState()
    val releaseInfo by viewModel.releaseInfo.collectAsState()
    val updateError by viewModel.updateError.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val tabs = remember {
        listOf(
            NavTab(0, "状态", "状态与日志", Icons.Rounded.Terminal, Icons.Outlined.Terminal),
            NavTab(1, "mTLS", "连接与 mTLS", Icons.Rounded.Shield, Icons.Outlined.Shield),
            NavTab(2, "访问者", "访问者（Visitor）", Icons.Rounded.Hub, Icons.Outlined.Hub),
            NavTab(3, "代理", "代理（Proxy）", Icons.Rounded.Lan, Icons.Outlined.Lan),
        )
    }

    Scaffold(
        containerColor = tokens.pageBg,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.pageBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.cardBg,
                            border = BorderStroke(0.8.dp, tokens.cardBorder),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_brand_gopher),
                                contentDescription = "FRPC",
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = tabs[selectedTab].title,
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // 检查更新按钮（有新版自动显示提示绿点）
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showUpdateSheet = true
                                if (releaseInfo == null && !checkingUpdate) {
                                    viewModel.checkForUpdates(silent = false)
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.cardBg,
                            border = BorderStroke(
                                0.8.dp,
                                if (releaseInfo?.hasUpdate == true) tokens.emerald.copy(alpha = 0.55f) else tokens.cardBorder,
                            ),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "检查更新",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (releaseInfo?.hasUpdate == true) tokens.emerald else tokens.textSecondary,
                                )
                                if (releaseInfo?.hasUpdate == true) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(tokens.emerald)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showTomlDialog = true
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.cardBg,
                            border = BorderStroke(0.8.dp, tokens.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = "预览 TOML",
                                    modifier = Modifier.size(15.dp),
                                    tint = tokens.accent,
                                )
                                Text(
                                    text = "TOML",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = tokens.cardElevated,
                    contentColor = tokens.textPrimary,
                )
            }
        },
        bottomBar = {
            Surface(
                color = tokens.navBarBg,
                tonalElevation = 0.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = tokens.cardBorder, thickness = 0.7.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        tabs.forEach { tab ->
                            val active = selectedTab == tab.index
                            val interaction = remember { MutableInteractionSource() }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                    ) {
                                        if (selectedTab != tab.index) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedTab = tab.index
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) tokens.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (active) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(21.dp),
                                        tint = if (active) tokens.accent else tokens.textMuted,
                                    )
                                }
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) tokens.accent else tokens.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn = slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) {
                        if (forward) it / 16 else -it / 16
                    }
                    val slideOut = slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) {
                        if (forward) -it / 16 else it / 16
                    }
                    (fadeIn(tween(220)) + slideIn) togetherWith (fadeOut(tween(150)) + slideOut)
                },
                label = "tabTransition",
            ) { tabIndex ->
                when (tabIndex) {
                    0 -> StatusLogsScreen(
                        status = status,
                        frpcVersion = frpcVersion,
                        lastError = lastError,
                        config = savedConfig,
                        certStatus = certStatus,
                        logs = logs,
                        onStart = viewModel::startService,
                        onRestart = viewModel::restartService,
                        onStop = viewModel::stopService,
                        onClearLogs = viewModel::clearLogs,
                        onNotify = { msg -> uiScope.launch { snackbarHostState.showSnackbar(msg) } },
                    )
                    1 -> ServerMtlsScreen(
                        config = draftConfig,
                        isDirty = draftConfig != savedConfig,
                        saving = saving,
                        certStatus = certStatus,
                        onUpdate = viewModel::updateDraft,
                        onSave = { restart -> viewModel.saveConfig(restartIfRunning = restart, startNow = restart) },
                        onDiscard = viewModel::discardChanges,
                        onImportZip = viewModel::importCertZip,
                        onImportSingle = viewModel::importSingleCert,
                        onClearCerts = viewModel::clearAllCerts,
                    )
                    2 -> VisitorsScreen(
                        visitors = draftConfig.visitors,
                        onUpsert = viewModel::upsertVisitor,
                        onDelete = viewModel::deleteVisitor,
                        onToggle = viewModel::toggleVisitor,
                    )
                    3 -> ProxiesScreen(
                        proxies = draftConfig.proxies,
                        onUpsert = viewModel::upsertProxy,
                        onDelete = viewModel::deleteProxy,
                        onToggle = viewModel::toggleProxy,
                    )
                }
            }
        }
    }

    if (showTomlDialog) {
        TomlPreviewDialog(
            toml = viewModel.generatePreviewToml(),
            onDismiss = { showTomlDialog = false },
            onCopied = {
                showTomlDialog = false
                uiScope.launch { snackbarHostState.showSnackbar("已复制 frpc.toml 到剪贴板") }
            },
        )
    }

    if (showUpdateSheet) {
        UpdateBottomSheet(
            currentFrpVersion = frpcVersion,
            checking = checkingUpdate,
            releaseInfo = releaseInfo,
            errorMessage = updateError,
            downloadProgress = downloadProgress,
            repoUrl = viewModel.githubRepoUrl,
            onCheckAgain = { viewModel.checkForUpdates(silent = false) },
            onDownloadAndInstall = viewModel::downloadAndInstallLatest,
            onDismiss = { showUpdateSheet = false },
        )
    }
}
