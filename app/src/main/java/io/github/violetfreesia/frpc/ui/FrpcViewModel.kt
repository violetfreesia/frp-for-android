package io.github.violetfreesia.frpc.ui

import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import io.github.violetfreesia.frpc.FrpcApplication
import io.github.violetfreesia.frpc.data.CertRepository
import io.github.violetfreesia.frpc.data.ReleaseInfo
import io.github.violetfreesia.frpc.data.TomlGenerator
import io.github.violetfreesia.frpc.model.CertBundleStatus
import io.github.violetfreesia.frpc.model.FrpcConfig
import io.github.violetfreesia.frpc.model.FrpcStatus
import io.github.violetfreesia.frpc.model.ProxyRule
import io.github.violetfreesia.frpc.model.VisitorRule
import io.github.violetfreesia.frpc.service.FrpcService

class FrpcViewModel(private val app: FrpcApplication) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _savedConfig = MutableStateFlow(app.configRepository.load())
    private val _draftConfig = MutableStateFlow(_savedConfig.value)
    val draftConfig: StateFlow<FrpcConfig> = _draftConfig.asStateFlow()
    val savedConfig: StateFlow<FrpcConfig> = _savedConfig.asStateFlow()

    private val _certStatus = MutableStateFlow(app.certRepository.getBundleStatus())
    val certStatus: StateFlow<CertBundleStatus> = _certStatus.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _checkingUpdate = MutableStateFlow(false)
    val checkingUpdate: StateFlow<Boolean> = _checkingUpdate.asStateFlow()

    private val _releaseInfo = MutableStateFlow<ReleaseInfo?>(null)
    val releaseInfo: StateFlow<ReleaseInfo?> = _releaseInfo.asStateFlow()

    private val _updateError = MutableStateFlow<String?>(null)
    val updateError: StateFlow<String?> = _updateError.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val status: StateFlow<FrpcStatus> = app.processManager.status
    val logs: StateFlow<List<String>> = app.processManager.logs
    val frpcVersion: StateFlow<String?> = app.processManager.frpcVersion
    val lastError: StateFlow<String?> = app.processManager.lastError

    val githubRepoUrl: String
        get() = app.updateChecker.repoUrl

    init {
        checkForUpdates(silent = true)
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_checkingUpdate.value) return
        scope.launch {
            _checkingUpdate.value = true
            _updateError.value = null
            try {
                val res = app.updateChecker.checkLatest(frpcVersion.value)
                res.onSuccess { info ->
                    _releaseInfo.value = info
                    if (!silent) {
                        if (info.hasUpdate) {
                            emitMessage("发现新版本：${info.tagName}")
                        } else {
                            emitMessage("当前已是最新版本（${info.tagName}）")
                        }
                    }
                }.onFailure { err ->
                    _updateError.value = err.message ?: "检查更新失败"
                    if (!silent) {
                        emitMessage(err.message ?: "检查更新失败")
                    }
                }
            } finally {
                _checkingUpdate.value = false
            }
        }
    }

    fun downloadAndInstallLatest() {
        val info = _releaseInfo.value ?: return
        val apkUrl = info.apkUrl
        if (apkUrl.isNullOrBlank()) {
            emitMessage("该 Release 未附带 APK 文件，请前往 GitHub 查看")
            return
        }
        if (_downloadProgress.value != null) return

        scope.launch {
            _downloadProgress.value = 0f
            try {
                val fileName = info.apkName ?: "${info.tagName}.apk"
                val result = app.updateChecker.downloadApk(apkUrl, fileName) { progress ->
                    _downloadProgress.value = progress
                }
                result.onSuccess { apkFile ->
                    runCatching {
                        val intent = app.updateChecker.buildInstallIntent(apkFile)
                        app.startActivity(intent)
                    }.onFailure { err ->
                        emitMessage("调起安装器失败：${err.message}")
                    }
                }.onFailure { err ->
                    emitMessage(err.message ?: "下载更新失败")
                }
            } finally {
                _downloadProgress.value = null
            }
        }
    }

    fun updateDraft(transform: (FrpcConfig) -> FrpcConfig) {
        _draftConfig.update(transform)
    }

    fun discardChanges() {
        _draftConfig.value = _savedConfig.value
        emitMessage("已还原未保存修改")
    }

    fun generatePreviewToml(): String = TomlGenerator.generate(_draftConfig.value)

    fun saveConfig(restartIfRunning: Boolean = false, startNow: Boolean = false) {
        val candidate = _draftConfig.value
        val validationError = validate(candidate)
        if (validationError != null) {
            emitMessage(validationError)
            return
        }

        scope.launch {
            _saving.value = true
            try {
                val verifyResult = app.processManager.verifyConfig(candidate)
                if (verifyResult.isFailure) {
                    val reason = verifyResult.exceptionOrNull()?.message ?: "配置校验失败"
                    emitMessage("frpc 校验未通过：$reason")
                    return@launch
                }
                app.configRepository.save(candidate)
                _savedConfig.value = candidate
                when {
                    startNow || (restartIfRunning && status.value == FrpcStatus.RUNNING) -> {
                        FrpcService.restart(app)
                        emitMessage("配置已保存并重新启动 frpc")
                    }
                    else -> emitMessage("配置已通过 frpc verify 校验并保存")
                }
            } finally {
                _saving.value = false
            }
        }
    }

    fun startService() {
        val current = _savedConfig.value
        if (current.serverAddr.isBlank()) {
            emitMessage("请先在「连接与 mTLS」配置服务端地址")
            return
        }
        FrpcService.start(app)
    }

    fun restartService() {
        FrpcService.restart(app)
    }

    fun stopService() {
        FrpcService.stop(app)
    }

    fun clearLogs() {
        app.processManager.clearLogs()
    }

    fun importCertZip(uri: Uri) {
        val result = app.certRepository.importZipBundle(uri)
        result.onSuccess { slots ->
            refreshCertsAndBindPaths()
            val names = slots.joinToString("、") { it.label }
            emitMessage("已导入：$names（已自动填充 mTLS 路径）")
        }.onFailure { err ->
            emitMessage("导入证书包失败：${err.message}")
        }
    }

    fun importSingleCert(slot: CertRepository.CertSlot, uri: Uri) {
        val result = app.certRepository.importSingle(slot, uri)
        result.onSuccess {
            refreshCertsAndBindPaths()
            emitMessage("已导入${slot.label}")
        }.onFailure { err ->
            emitMessage("导入失败：${err.message}")
        }
    }

    fun clearAllCerts() {
        app.certRepository.clearAll()
        _certStatus.value = app.certRepository.getBundleStatus()
        _draftConfig.update {
            it.copy(
                tls = it.tls.copy(
                    certFile = "",
                    keyFile = "",
                    trustedCaFile = "",
                )
            )
        }
        emitMessage("已清除应用内保存的证书文件")
    }

    fun upsertVisitor(rule: VisitorRule) {
        _draftConfig.update { cfg ->
            val exists = cfg.visitors.any { it.id == rule.id }
            val next = if (exists) {
                cfg.visitors.map { if (it.id == rule.id) rule else it }
            } else {
                cfg.visitors + rule
            }
            cfg.copy(visitors = next)
        }
        saveConfig(restartIfRunning = true)
    }

    fun deleteVisitor(id: String) {
        _draftConfig.update { cfg -> cfg.copy(visitors = cfg.visitors.filterNot { it.id == id }) }
        saveConfig(restartIfRunning = true)
    }

    fun toggleVisitor(id: String, enabled: Boolean) {
        _draftConfig.update { cfg ->
            cfg.copy(visitors = cfg.visitors.map { if (it.id == id) it.copy(enabled = enabled) else it })
        }
        saveConfig(restartIfRunning = true)
    }

    fun upsertProxy(rule: ProxyRule) {
        _draftConfig.update { cfg ->
            val exists = cfg.proxies.any { it.id == rule.id }
            val next = if (exists) {
                cfg.proxies.map { if (it.id == rule.id) rule else it }
            } else {
                cfg.proxies + rule
            }
            cfg.copy(proxies = next)
        }
        saveConfig(restartIfRunning = true)
    }

    fun deleteProxy(id: String) {
        _draftConfig.update { cfg -> cfg.copy(proxies = cfg.proxies.filterNot { it.id == id }) }
        saveConfig(restartIfRunning = true)
    }

    fun toggleProxy(id: String, enabled: Boolean) {
        _draftConfig.update { cfg ->
            cfg.copy(proxies = cfg.proxies.map { if (it.id == id) it.copy(enabled = enabled) else it })
        }
        saveConfig(restartIfRunning = true)
    }

    private fun refreshCertsAndBindPaths() {
        val bundle = app.certRepository.getBundleStatus()
        _certStatus.value = bundle
        _draftConfig.update { cfg ->
            cfg.copy(
                tls = cfg.tls.copy(
                    enable = true,
                    trustedCaFile = if (bundle.ca.exists) bundle.ca.path else cfg.tls.trustedCaFile,
                    certFile = if (bundle.clientCert.exists) bundle.clientCert.path else cfg.tls.certFile,
                    keyFile = if (bundle.clientKey.exists) bundle.clientKey.path else cfg.tls.keyFile,
                    serverName = cfg.tls.serverName.ifBlank { cfg.serverAddr },
                )
            )
        }
    }

    private fun validate(cfg: FrpcConfig): String? {
        if (cfg.serverAddr.isBlank()) return "服务端地址不能为空"
        if (cfg.serverPort !in 1..65535) return "服务端端口必须为 1–65535"
        val hasCert = cfg.tls.certFile.isNotBlank()
        val hasKey = cfg.tls.keyFile.isNotBlank()
        if (hasCert != hasKey) return "客户端证书与客户端私钥必须成对配置"
        return null
    }

    private fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }
}
