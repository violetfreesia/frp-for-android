package io.github.violetfreesia.frpc

import android.app.Application
import io.github.violetfreesia.frpc.data.CertRepository
import io.github.violetfreesia.frpc.data.ConfigRepository
import io.github.violetfreesia.frpc.data.UpdateChecker
import io.github.violetfreesia.frpc.process.FrpcProcessManager

class FrpcApplication : Application() {

    lateinit var configRepository: ConfigRepository
        private set

    lateinit var certRepository: CertRepository
        private set

    lateinit var processManager: FrpcProcessManager
        private set

    lateinit var updateChecker: UpdateChecker
        private set

    override fun onCreate() {
        super.onCreate()
        configRepository = ConfigRepository(this)
        certRepository = CertRepository(this)
        processManager = FrpcProcessManager(this, configRepository)
        updateChecker = UpdateChecker(this)
    }
}
