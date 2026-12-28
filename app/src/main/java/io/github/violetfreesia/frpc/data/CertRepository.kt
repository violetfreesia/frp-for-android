package io.github.violetfreesia.frpc.data

import android.content.Context
import android.net.Uri
import io.github.violetfreesia.frpc.model.CertBundleStatus
import io.github.violetfreesia.frpc.model.CertSlotInfo
import java.io.ByteArrayInputStream
import java.io.File
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

class CertRepository(private val context: Context) {

    enum class CertSlot(val fileName: String, val label: String) {
        CA("ca.crt", "受信任 CA 证书"),
        CLIENT_CERT("frpc.crt", "客户端证书"),
        CLIENT_KEY("frpc.key", "客户端私钥"),
    }

    val certsDir: File
        get() = File(context.filesDir, "certs").apply {
            if (!exists()) {
                mkdirs()
                setReadable(false, false)
                setReadable(true, true)
                setWritable(false, false)
                setWritable(true, true)
                setExecutable(false, false)
                setExecutable(true, true)
            }
        }

    fun fileFor(slot: CertSlot): File = File(certsDir, slot.fileName)

    fun getBundleStatus(): CertBundleStatus = CertBundleStatus(
        ca = inspectSlot(CertSlot.CA),
        clientCert = inspectSlot(CertSlot.CLIENT_CERT),
        clientKey = inspectSlot(CertSlot.CLIENT_KEY),
    )

    fun importSingle(slot: CertSlot, uri: Uri): Result<CertSlotInfo> = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法读取所选文件")
        require(bytes.isNotEmpty()) { "文件内容为空" }
        validateContent(slot, bytes)
        writeSecure(fileFor(slot), bytes)
        inspectSlot(slot)
    }

    /**
     * 一键导入包含 mTLS 证书的 .zip 压缩包（自动识别 ca.crt / *.crt / *.key）
     */
    fun importZipBundle(uri: Uri): Result<List<CertSlot>> = runCatching {
        val imported = mutableListOf<CertSlot>()
        val entries = mutableMapOf<String, ByteArray>()

        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val base = entry.name.substringAfterLast('/').lowercase(Locale.ROOT)
                        if (base.isNotEmpty() && !base.startsWith("._") && !base.startsWith(".")) {
                            entries[base] = zis.readBytes()
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: error("无法打开所选 ZIP 文件")

        val caBytes = entries.entries.firstOrNull { (name, _) ->
            name == "ca.crt" || name == "ca.pem" || name.contains("chain") || name.contains("ca.")
        }?.value
        val keyBytes = entries.entries.firstOrNull { (name, _) ->
            name.endsWith(".key")
        }?.value
        val certBytes = entries.entries.firstOrNull { (name, _) ->
            (name.endsWith(".crt") || name.endsWith(".pem")) &&
                name != "ca.crt" && name != "ca.pem" && !name.contains("chain") && !name.contains("ca.")
        }?.value

        if (caBytes != null) {
            validateContent(CertSlot.CA, caBytes)
            writeSecure(fileFor(CertSlot.CA), caBytes)
            imported += CertSlot.CA
        }
        if (certBytes != null) {
            validateContent(CertSlot.CLIENT_CERT, certBytes)
            writeSecure(fileFor(CertSlot.CLIENT_CERT), certBytes)
            imported += CertSlot.CLIENT_CERT
        }
        if (keyBytes != null) {
            validateContent(CertSlot.CLIENT_KEY, keyBytes)
            writeSecure(fileFor(CertSlot.CLIENT_KEY), keyBytes)
            imported += CertSlot.CLIENT_KEY
        }

        require(imported.isNotEmpty()) {
            "ZIP 包中未识别到 ca.crt / *.crt / *.key 文件"
        }
        imported
    }

    fun clearAll() {
        CertSlot.entries.forEach { fileFor(it).delete() }
    }

    private fun validateContent(slot: CertSlot, bytes: ByteArray) {
        val text = bytes.toString(Charsets.UTF_8)
        when (slot) {
            CertSlot.CA, CertSlot.CLIENT_CERT -> {
                require(text.contains("BEGIN CERTIFICATE")) {
                    "${slot.label} 必须是 PEM 格式证书（包含 BEGIN CERTIFICATE）"
                }
                val cf = CertificateFactory.getInstance("X.509")
                val certs = cf.generateCertificates(ByteArrayInputStream(bytes))
                require(certs.isNotEmpty()) { "未能解析出有效的 X.509 证书" }
            }
            CertSlot.CLIENT_KEY -> {
                require(text.contains("PRIVATE KEY")) {
                    "客户端私钥必须是 PEM 格式（包含 PRIVATE KEY）"
                }
            }
        }
    }

    private fun writeSecure(target: File, bytes: ByteArray) {
        target.writeBytes(bytes)
        target.setReadable(false, false)
        target.setReadable(true, true)
        target.setWritable(false, false)
        target.setWritable(true, true)
    }

    private fun inspectSlot(slot: CertSlot): CertSlotInfo {
        val f = fileFor(slot)
        if (!f.exists()) {
            return CertSlotInfo(exists = false, path = f.absolutePath)
        }
        if (slot == CertSlot.CLIENT_KEY) {
            return CertSlotInfo(
                exists = true,
                path = f.absolutePath,
                fileSize = f.length(),
                subject = "PEM 私钥（已私有保护 0600）",
            )
        }
        return runCatching {
            val cf = CertificateFactory.getInstance("X.509")
            val certs = f.inputStream().use { cf.generateCertificates(it) }
            val leaf = certs.firstOrNull() as? X509Certificate
            if (leaf != null) {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val remainDays = TimeUnit.MILLISECONDS.toDays(
                    leaf.notAfter.time - System.currentTimeMillis()
                )
                CertSlotInfo(
                    exists = true,
                    path = f.absolutePath,
                    fileSize = f.length(),
                    subject = extractCn(leaf.subjectX500Principal.name),
                    issuer = extractCn(leaf.issuerX500Principal.name),
                    notAfter = fmt.format(leaf.notAfter),
                    remainingDays = remainDays,
                )
            } else {
                CertSlotInfo(exists = true, path = f.absolutePath, fileSize = f.length())
            }
        }.getOrElse {
            CertSlotInfo(exists = true, path = f.absolutePath, fileSize = f.length())
        }
    }

    private fun extractCn(dn: String): String {
        val cn = dn.split(",")
            .map { it.trim() }
            .firstOrNull { it.startsWith("CN=", ignoreCase = true) }
            ?.substringAfter("=")
        return cn ?: dn
    }
}
