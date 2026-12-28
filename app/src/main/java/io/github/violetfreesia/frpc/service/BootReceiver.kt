package io.github.violetfreesia.frpc.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.violetfreesia.frpc.FrpcApplication

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? FrpcApplication ?: return
        val cfg = app.configRepository.load()
        if (cfg.autoStartOnBoot && cfg.serverAddr.isNotBlank()) {
            FrpcService.start(context)
        }
    }
}
