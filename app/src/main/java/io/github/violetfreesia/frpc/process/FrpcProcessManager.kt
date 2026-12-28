package io.github.violetfreesia.frpc.process

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.violetfreesia.frpc.data.ConfigRepository
import io.github.violetfreesia.frpc.data.TomlGenerator
import io.github.violetfreesia.frpc.model.FrpcConfig
import io.github.violetfreesia.frpc.model.FrpcStatus
import io.github.violetfreesia.frpc.service.FrpcTileService
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class FrpcProcessManager(
    private val context: Context,
    private val configRepository: ConfigRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow(FrpcStatus.STOPPED)
    val status: StateFlow<FrpcStatus> = _status.asStateFlow()

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _frpcVersion = MutableStateFlow<String?>(null)
    val frpcVersion: StateFlow<String?> = _frpcVersion.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    @Volatile
    private var activeProcess: Process? = null
    private var readerJob: Job? = null

    private val maxLogLines = 1000

    val binaryFile: File
        get() = File(context.applicationInfo.nativeLibraryDir, "libfrpc.so")

    init {
        scope.launch {
            _frpcVersion.value = probeVersion()
        }
    }

    private fun probeVersion(): String? = runCatching {
        val bin = binaryFile
        if (!bin.exists()) return@runCatching null
        val proc = ProcessBuilder(bin.absolutePath, "-v")
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader().readText().trim()
        proc.waitFor(3, TimeUnit.SECONDS)
        out.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
    }.getOrNull()

    suspend fun verifyConfig(config: FrpcConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bin = binaryFile
            require(bin.exists()) { "未找到 frpc 内核文件（${bin.absolutePath}）" }
            val toml = TomlGenerator.generate(config)
            val tmpFile = configRepository.writeVerifyTempFile(toml)
            try {
                val proc = ProcessBuilder(bin.absolutePath, "verify", "-c", tmpFile.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                val output = proc.inputStream.bufferedReader().readText().trim()
                val finished = proc.waitFor(8, TimeUnit.SECONDS)
                if (!finished) {
                    proc.destroyForcibly()
                    error("frpc verify 校验超时")
                }
                if (proc.exitValue() != 0) {
                    error(output.ifBlank { "配置校验失败（退出码 ${proc.exitValue()}）" })
                }
            } finally {
                tmpFile.delete()
            }
        }
    }

    @Synchronized
    fun start(): Result<Unit> {
        if (activeProcess?.isAlive == true) {
            return Result.success(Unit)
        }
        val bin = binaryFile
        if (!bin.exists()) {
            val msg = "未找到 frpc 内核二进制：${bin.absolutePath}"
            _lastError.value = msg
            _status.value = FrpcStatus.ERROR
            appendSystemLog("ERROR: $msg")
            notifyTile()
            return Result.failure(IllegalStateException(msg))
        }

        val config = configRepository.load()
        configRepository.save(config)
        val tomlFile = configRepository.frpcTomlFile

        _status.value = FrpcStatus.STARTING
        _lastError.value = null
        notifyTile()

        return runCatching {
            appendSystemLog("正在启动 frpc (${_frpcVersion.value ?: "unknown"}) -> ${config.serverAddr}:${config.serverPort}")
            val proc = ProcessBuilder(bin.absolutePath, "-c", tomlFile.absolutePath)
                .directory(context.filesDir)
                .redirectErrorStream(true)
                .start()

            activeProcess = proc
            _status.value = FrpcStatus.RUNNING
            notifyTile()

            readerJob?.cancel()
            readerJob = scope.launch {
                try {
                    BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                        while (isActive) {
                            val line = reader.readLine() ?: break
                            appendLog(line)
                        }
                    }
                } catch (_: Exception) {
                    // 进程被主动停止时流关闭属正常现象
                } finally {
                    val exitCode = runCatching { proc.waitFor() }.getOrDefault(-1)
                    synchronized(this@FrpcProcessManager) {
                        if (activeProcess === proc) {
                            activeProcess = null
                            if (_status.value != FrpcStatus.STOPPED) {
                                _status.value = if (exitCode == 0) FrpcStatus.STOPPED else FrpcStatus.ERROR
                                if (exitCode != 0) {
                                    _lastError.value = "frpc 异常退出（退出码 $exitCode）"
                                }
                                appendSystemLog("frpc 进程已退出（退出码 $exitCode）")
                            }
                            notifyTile()
                        }
                    }
                }
            }
        }.onFailure { err ->
            _lastError.value = err.message ?: "启动 frpc 失败"
            _status.value = FrpcStatus.ERROR
            appendSystemLog("ERROR: ${err.message}")
            notifyTile()
        }
    }

    @Synchronized
    fun stop() {
        val proc = activeProcess
        activeProcess = null
        _status.value = FrpcStatus.STOPPED
        readerJob?.cancel()
        readerJob = null
        if (proc != null) {
            runCatching {
                proc.destroy()
                if (!proc.waitFor(2, TimeUnit.SECONDS)) {
                    proc.destroyForcibly()
                }
            }
            appendSystemLog("已停止 frpc 进程")
        }
        notifyTile()
    }

    fun restart(): Result<Unit> {
        stop()
        return start()
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    private fun appendSystemLog(message: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        appendLog("[$ts] [app] $message")
    }

    private fun appendLog(line: String) {
        _logs.update { current ->
            if (current.size >= maxLogLines) {
                current.drop(current.size - maxLogLines + 1) + line
            } else {
                current + line
            }
        }
    }

    private fun notifyTile() {
        runCatching {
            TileService.requestListeningState(
                context,
                ComponentName(context, FrpcTileService::class.java)
            )
        }
    }
}
