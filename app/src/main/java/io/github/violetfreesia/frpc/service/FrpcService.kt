package io.github.violetfreesia.frpc.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import io.github.violetfreesia.frpc.FrpcApplication
import io.github.violetfreesia.frpc.MainActivity
import io.github.violetfreesia.frpc.R

class FrpcService : Service() {

    companion object {
        const val ACTION_START = "io.github.violetfreesia.frpc.action.START"
        const val ACTION_STOP = "io.github.violetfreesia.frpc.action.STOP"
        const val ACTION_RESTART = "io.github.violetfreesia.frpc.action.RESTART"

        private const val CHANNEL_ID = "frpc_tunnel_channel"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, FrpcService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun restart(context: Context) {
            val intent = Intent(context, FrpcService::class.java).setAction(ACTION_RESTART)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FrpcService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }

    private val app: FrpcApplication
        get() = application as FrpcApplication

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                app.processManager.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESTART -> {
                promoteForeground()
                app.processManager.restart()
            }
            else -> {
                promoteForeground()
                app.processManager.start()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        app.processManager.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun promoteForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "FRPC 后台隧道服务",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "保持 frpc 隧道在后台持续运行"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val cfg = app.configRepository.load()
        val mtlsActive = cfg.tls.enable &&
            cfg.tls.certFile.isNotBlank() &&
            cfg.tls.keyFile.isNotBlank() &&
            cfg.tls.trustedCaFile.isNotBlank()
        val modeTag = when {
            mtlsActive -> "mTLS 双向认证"
            cfg.tls.enable -> "TLS 加密"
            else -> "明文 TCP"
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val restartIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FrpcService::class.java).setAction(ACTION_RESTART),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, FrpcService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_frpc)
            .setContentTitle("FRPC 运行中 · $modeTag")
            .setContentText("${cfg.serverAddr}:${cfg.serverPort}")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "重启", restartIntent)
            .addAction(0, "停止", stopIntent)
            .build()
    }
}
