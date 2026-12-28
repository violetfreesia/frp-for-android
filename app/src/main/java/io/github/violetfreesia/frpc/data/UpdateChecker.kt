package io.github.violetfreesia.frpc.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import io.github.violetfreesia.frpc.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = "",
)

data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkName: String?,
    val apkUrl: String?,
    val apkSize: Long,
    val remoteAppVersion: String?,
    val remoteFrpVersion: String?,
    val hasUpdate: Boolean,
)

object VersionComparator {

    private val appVerRegex = Regex("""v?(\d+(?:\.\d+)+)""")
    private val frpVerRegex = Regex("""frp[c]?[-_]?v?(\d+(?:\.\d+)+)""", RegexOption.IGNORE_CASE)

    fun extractAppVersion(tag: String): String? = appVerRegex.find(tag)?.groupValues?.getOrNull(1)

    fun extractFrpVersion(tag: String, title: String = "", assetName: String = ""): String? {
        return frpVerRegex.find(tag)?.groupValues?.getOrNull(1)
            ?: frpVerRegex.find(title)?.groupValues?.getOrNull(1)
            ?: frpVerRegex.find(assetName)?.groupValues?.getOrNull(1)
    }

    fun compareSemver(a: String, b: String): Int {
        val pa = a.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun isNewerRelease(
        currentAppVersion: String,
        currentFrpVersion: String,
        remoteTag: String,
        remoteTitle: String = "",
        remoteAssetName: String = "",
    ): Boolean {
        val remoteApp = extractAppVersion(remoteTag)
        val remoteFrp = extractFrpVersion(remoteTag, remoteTitle, remoteAssetName)

        if (remoteApp != null && compareSemver(remoteApp, currentAppVersion) > 0) {
            return true
        }
        if (remoteFrp != null && currentFrpVersion.isNotBlank() && compareSemver(remoteFrp, currentFrpVersion) > 0) {
            return true
        }
        return false
    }
}

class UpdateChecker(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    val repoUrl: String
        get() = "https://github.com/${BuildConfig.GITHUB_REPO}"

    val releasesPageUrl: String
        get() = "$repoUrl/releases"

    suspend fun checkLatest(currentFrpVersion: String?): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "frp-for-android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code == 404) {
                error("仓库暂未发布任何 Release 版本")
            }
            if (code !in 200..299) {
                error("检查更新失败（HTTP $code）")
            }

            val dto = json.decodeFromString(GitHubReleaseDto.serializer(), body)
            val apkAsset = dto.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) && it.name.contains("arm64", ignoreCase = true)
            } ?: dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

            val localFrp = currentFrpVersion?.takeIf { it.isNotBlank() } ?: BuildConfig.BUNDLED_FRP_VERSION
            val remoteApp = VersionComparator.extractAppVersion(dto.tagName)
            val remoteFrp = VersionComparator.extractFrpVersion(
                dto.tagName,
                dto.name,
                apkAsset?.name.orEmpty(),
            )
            val hasUpdate = VersionComparator.isNewerRelease(
                currentAppVersion = BuildConfig.VERSION_NAME,
                currentFrpVersion = localFrp,
                remoteTag = dto.tagName,
                remoteTitle = dto.name,
                remoteAssetName = apkAsset?.name.orEmpty(),
            )

            ReleaseInfo(
                tagName = dto.tagName,
                title = dto.name.ifBlank { dto.tagName },
                notes = dto.body.trim(),
                htmlUrl = dto.htmlUrl.ifBlank { releasesPageUrl },
                publishedAt = dto.publishedAt.take(10),
                apkName = apkAsset?.name,
                apkUrl = apkAsset?.downloadUrl,
                apkSize = apkAsset?.size ?: 0L,
                remoteAppVersion = remoteApp,
                remoteFrpVersion = remoteFrp,
                hasUpdate = hasUpdate,
            )
        }
    }

    suspend fun downloadApk(
        apkUrl: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            updatesDir.listFiles()?.forEach { it.delete() }
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "update.apk" }
            val outFile = File(updatesDir, safeName)

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "frp-for-android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                error("下载 APK 失败（HTTP $code）")
            }

            val total = conn.contentLengthLong
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            conn.disconnect()
            onProgress(1f)
            outFile
        }
    }

    fun buildInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
