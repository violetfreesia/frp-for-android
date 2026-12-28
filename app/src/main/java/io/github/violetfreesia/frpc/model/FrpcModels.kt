package io.github.violetfreesia.frpc.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class FrpcConfig(
    val serverAddr: String = "",
    val serverPort: Int = 7000,
    val authToken: String = "",
    val natHoleStunServer: String = "stun.easyvoip.com:3478",
    // Android 缺少 /etc/resolv.conf，默认指定公共 DNS 避免 Go 静态二进制解析域名失败
    val dnsServer: String = "223.5.5.5",
    val loginFailExit: Boolean = false,
    val autoStartOnBoot: Boolean = false,
    val tls: TlsConfig = TlsConfig(),
    val visitors: List<VisitorRule> = emptyList(),
    val proxies: List<ProxyRule> = emptyList(),
)

@Serializable
data class TlsConfig(
    val enable: Boolean = true,
    val certFile: String = "",
    val keyFile: String = "",
    val trustedCaFile: String = "",
    val serverName: String = "",
    val disableCustomTLSFirstByte: Boolean = true,
)

@Serializable
data class VisitorRule(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val type: String = "xtcp", // xtcp | stcp | sudp
    val enabled: Boolean = true,
    val serverName: String = "",
    val secretKey: String = "",
    val bindAddr: String = "127.0.0.1",
    val bindPort: Int = 3389,
    val keepTunnelOpen: Boolean = false,
)

@Serializable
data class ProxyRule(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val type: String = "tcp", // tcp | udp | http | https | stcp | xtcp
    val enabled: Boolean = true,
    val localIp: String = "127.0.0.1",
    val localPort: Int = 8080,
    val remotePort: Int? = null,
    val customDomain: String = "",
    val secretKey: String = "",
)

data class CertSlotInfo(
    val exists: Boolean = false,
    val path: String = "",
    val fileSize: Long = 0L,
    val subject: String = "",
    val issuer: String = "",
    val notAfter: String = "",
    val remainingDays: Long? = null,
)

data class CertBundleStatus(
    val ca: CertSlotInfo = CertSlotInfo(),
    val clientCert: CertSlotInfo = CertSlotInfo(),
    val clientKey: CertSlotInfo = CertSlotInfo(),
) {
    val isMtlsReady: Boolean
        get() = ca.exists && clientCert.exists && clientKey.exists
}

enum class FrpcStatus {
    STOPPED,
    STARTING,
    RUNNING,
    ERROR,
}
