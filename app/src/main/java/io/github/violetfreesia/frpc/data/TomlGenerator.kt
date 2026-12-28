package io.github.violetfreesia.frpc.data

import io.github.violetfreesia.frpc.model.FrpcConfig

object TomlGenerator {

    fun generate(config: FrpcConfig): String = buildString {
        appendLine("serverAddr = ${quote(config.serverAddr.trim())}")
        appendLine("serverPort = ${config.serverPort}")
        if (config.natHoleStunServer.trim().isNotEmpty()) {
            appendLine("natHoleStunServer = ${quote(config.natHoleStunServer.trim())}")
        }
        if (config.dnsServer.trim().isNotEmpty()) {
            appendLine("dnsServer = ${quote(config.dnsServer.trim())}")
        }
        appendLine("loginFailExit = ${config.loginFailExit}")

        appendLine()
        appendLine("[auth]")
        appendLine("method = \"token\"")
        if (config.authToken.isNotEmpty()) {
            appendLine("token = ${quote(config.authToken)}")
        }

        appendLine()
        appendLine("[log]")
        appendLine("to = \"console\"")
        appendLine("level = \"info\"")
        appendLine("disablePrintColor = true")

        val tls = config.tls
        val hasTlsFields = !tls.enable ||
            !tls.disableCustomTLSFirstByte ||
            tls.certFile.isNotBlank() ||
            tls.keyFile.isNotBlank() ||
            tls.trustedCaFile.isNotBlank() ||
            tls.serverName.isNotBlank()

        if (hasTlsFields) {
            appendLine()
            appendLine("[transport.tls]")
            appendLine("enable = ${tls.enable}")
            if (tls.certFile.isNotBlank()) {
                appendLine("certFile = ${quote(tls.certFile.trim())}")
            }
            if (tls.keyFile.isNotBlank()) {
                appendLine("keyFile = ${quote(tls.keyFile.trim())}")
            }
            if (tls.trustedCaFile.isNotBlank()) {
                appendLine("trustedCaFile = ${quote(tls.trustedCaFile.trim())}")
            }
            if (tls.serverName.isNotBlank()) {
                appendLine("serverName = ${quote(tls.serverName.trim())}")
            }
            if (!tls.disableCustomTLSFirstByte) {
                appendLine("disableCustomTLSFirstByte = false")
            }
        }

        config.proxies.filter { it.enabled && it.name.isNotBlank() }.forEach { p ->
            appendLine()
            appendLine("[[proxies]]")
            appendLine("name = ${quote(p.name.trim())}")
            appendLine("type = ${quote(p.type.trim().lowercase())}")
            appendLine("localIP = ${quote(p.localIp.trim().ifEmpty { "127.0.0.1" })}")
            appendLine("localPort = ${p.localPort}")
            p.remotePort?.takeIf { it in 1..65535 }?.let {
                appendLine("remotePort = $it")
            }
            if (p.customDomain.isNotBlank()) {
                val domains = p.customDomain.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(", ") { quote(it) }
                if (domains.isNotEmpty()) {
                    appendLine("customDomains = [$domains]")
                }
            }
            if (p.secretKey.isNotBlank()) {
                appendLine("secretKey = ${quote(p.secretKey)}")
            }
        }

        config.visitors.filter { it.enabled && it.name.isNotBlank() }.forEach { v ->
            appendLine()
            appendLine("[[visitors]]")
            appendLine("name = ${quote(v.name.trim())}")
            appendLine("type = ${quote(v.type.trim().lowercase())}")
            appendLine("serverName = ${quote(v.serverName.trim())}")
            if (v.secretKey.isNotBlank()) {
                appendLine("secretKey = ${quote(v.secretKey)}")
            }
            appendLine("bindAddr = ${quote(v.bindAddr.trim().ifEmpty { "127.0.0.1" })}")
            appendLine("bindPort = ${v.bindPort}")
            if (v.keepTunnelOpen) {
                appendLine("keepTunnelOpen = true")
            }
        }
    }

    internal fun quote(raw: String): String {
        val escaped = buildString(raw.length + 2) {
            append('"')
            for (ch in raw) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
            append('"')
        }
        return escaped
    }
}
