package io.github.violetfreesia.frpc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.violetfreesia.frpc.data.TomlGenerator
import io.github.violetfreesia.frpc.model.FrpcConfig
import io.github.violetfreesia.frpc.model.ProxyRule
import io.github.violetfreesia.frpc.model.TlsConfig
import io.github.violetfreesia.frpc.model.VisitorRule

class TomlGeneratorTest {

    @Test
    fun generatesValidMtlsAndVisitorToml() {
        val cfg = FrpcConfig(
            serverAddr = "frp.example.com",
            serverPort = 7000,
            authToken = "demo-token\"quote",
            dnsServer = "223.5.5.5",
            loginFailExit = false,
            tls = TlsConfig(
                enable = true,
                certFile = "/data/user/0/io.github.violetfreesia.frpc/files/certs/frpc.crt",
                keyFile = "/data/user/0/io.github.violetfreesia.frpc/files/certs/frpc.key",
                trustedCaFile = "/data/user/0/io.github.violetfreesia.frpc/files/certs/ca.crt",
                serverName = "frp.example.com",
                disableCustomTLSFirstByte = true,
            ),
            visitors = listOf(
                VisitorRule(
                    name = "remote-rdp",
                    type = "xtcp",
                    enabled = true,
                    serverName = "my-rdp",
                    secretKey = "s3cr3t",
                    bindAddr = "127.0.0.1",
                    bindPort = 3389,
                    keepTunnelOpen = true,
                ),
                VisitorRule(
                    name = "disabled-visitor",
                    type = "stcp",
                    enabled = false,
                    serverName = "ignored",
                    bindPort = 9999,
                ),
            ),
            proxies = listOf(
                ProxyRule(
                    name = "phone-http",
                    type = "tcp",
                    enabled = true,
                    localIp = "127.0.0.1",
                    localPort = 8080,
                    remotePort = 18090,
                ),
            ),
        )

        val toml = TomlGenerator.generate(cfg)

        assertTrue(toml.contains("serverAddr = \"frp.example.com\""))
        assertTrue(toml.contains("serverPort = 7000"))
        assertTrue(toml.contains("dnsServer = \"223.5.5.5\""))
        assertTrue(toml.contains("loginFailExit = false"))
        assertTrue(toml.contains("token = \"demo-token\\\"quote\""))
        assertTrue(toml.contains("[transport.tls]"))
        assertTrue(toml.contains("certFile = \"/data/user/0/io.github.violetfreesia.frpc/files/certs/frpc.crt\""))
        assertTrue(toml.contains("keyFile = \"/data/user/0/io.github.violetfreesia.frpc/files/certs/frpc.key\""))
        assertTrue(toml.contains("trustedCaFile = \"/data/user/0/io.github.violetfreesia.frpc/files/certs/ca.crt\""))
        assertTrue(toml.contains("serverName = \"frp.example.com\""))
        assertTrue(toml.contains("[[visitors]]"))
        assertTrue(toml.contains("name = \"remote-rdp\""))
        assertTrue(toml.contains("keepTunnelOpen = true"))
        assertFalse(toml.contains("disabled-visitor"))
        assertTrue(toml.contains("[[proxies]]"))
        assertTrue(toml.contains("remotePort = 18090"))
    }
}
