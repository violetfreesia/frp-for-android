package io.github.violetfreesia.frpc.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.violetfreesia.frpc.FrpcApplication
import io.github.violetfreesia.frpc.model.FrpcStatus

class FrpcTileService : TileService() {

    private val app: FrpcApplication
        get() = application as FrpcApplication

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val status = app.processManager.status.value
        if (status == FrpcStatus.RUNNING || status == FrpcStatus.STARTING) {
            FrpcService.stop(this)
        } else {
            FrpcService.start(this)
        }
        syncTile()
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        val status = app.processManager.status.value
        val cfg = app.configRepository.load()
        val isActive = status == FrpcStatus.RUNNING || status == FrpcStatus.STARTING

        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "FRPC"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when (status) {
                FrpcStatus.RUNNING -> if (cfg.tls.certFile.isNotBlank()) "已连接 · mTLS" else "已连接"
                FrpcStatus.STARTING -> "启动中..."
                FrpcStatus.ERROR -> "异常"
                FrpcStatus.STOPPED -> "已停止"
            }
        }
        tile.updateTile()
    }
}
