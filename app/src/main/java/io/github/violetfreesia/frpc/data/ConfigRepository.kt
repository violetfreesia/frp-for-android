package io.github.violetfreesia.frpc.data

import android.content.Context
import kotlinx.serialization.json.Json
import io.github.violetfreesia.frpc.model.FrpcConfig
import java.io.File

class ConfigRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val configJsonFile: File
        get() = File(context.filesDir, "frpc_config.json")

    val frpcTomlFile: File
        get() = File(context.filesDir, "frpc.toml")

    fun load(): FrpcConfig {
        if (!configJsonFile.exists()) {
            return FrpcConfig()
        }
        return runCatching {
            json.decodeFromString(FrpcConfig.serializer(), configJsonFile.readText())
        }.getOrElse {
            FrpcConfig()
        }
    }

    fun save(config: FrpcConfig): String {
        val toml = TomlGenerator.generate(config)
        val encoded = json.encodeToString(FrpcConfig.serializer(), config)
        writePrivate(configJsonFile, encoded)
        writePrivate(frpcTomlFile, toml)
        return toml
    }

    fun writeVerifyTempFile(toml: String): File {
        val tmp = File(context.cacheDir, "frpc-verify.toml")
        writePrivate(tmp, toml)
        return tmp
    }

    private fun writePrivate(file: File, content: String) {
        file.writeText(content, Charsets.UTF_8)
        file.setReadable(false, false)
        file.setReadable(true, true)
        file.setWritable(false, false)
        file.setWritable(true, true)
    }
}
