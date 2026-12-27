package com.example.smsapp

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import org.json.JSONArray

internal data class AppUpdate(
    val versionName: String,
    val tagName: String,
    val downloadUrl: String,
    val assetSize: Long,
    val assetSha256: String?,
    val releasePage: String,
)

internal object UpdateManager {
    private const val RELEASES_URL = "https://api.github.com/repos/rahil4/SMS-APP/releases?per_page=20"
    private const val RELEASE_APK = "app-release.apk"
    private const val MAX_APK_BYTES = 150L * 1024L * 1024L

    @Throws(IOException::class)
    fun findUpdate(context: Context, currentVersion: String): AppUpdate? {
        val connection = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "SMS-App-Android")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException(LanguageSettings.localizedString(context, R.string.update_response_invalid, connection.responseCode))
            }
            val releasesJson = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val releases = JSONArray(releasesJson)
            for (index in 0 until releases.length()) {
                val release = releases.getJSONObject(index)
                if (release.optBoolean("draft", true)) continue
                val tag = release.optString("tag_name")
                val releaseVersion = normalizedVersion(tag) ?: continue
                if (compareVersions(releaseVersion, currentVersion) <= 0) continue

                val assets = release.optJSONArray("assets") ?: continue
                for (assetIndex in 0 until assets.length()) {
                    val asset = assets.getJSONObject(assetIndex)
                    if (asset.optString("name") != RELEASE_APK) continue
                    val url = asset.optString("browser_download_url").takeIf(String::isNotBlank) ?: continue
                    return AppUpdate(
                        versionName = releaseVersion,
                        tagName = tag,
                        downloadUrl = url,
                        assetSize = asset.optLong("size", -1L),
                        assetSha256 = asset.optString("digest").removePrefix("sha256:").takeIf { it.matches(Regex("[0-9a-fA-F]{64}")) },
                        releasePage = release.optString("html_url"),
                    )
                }
            }
            return null
        } finally {
            connection.disconnect()
        }
    }

    @Throws(IOException::class)
    suspend fun download(
        context: Context,
        update: AppUpdate,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): File {
        if (update.assetSize > MAX_APK_BYTES) throw IOException(LanguageSettings.localizedString(context, R.string.update_file_too_large))
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        val destination = File(directory, "sms-app-${update.versionName}.apk")
        val connection = (URL(update.downloadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SMS-App-Android")
            setRequestProperty("Accept", "application/octet-stream")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException(LanguageSettings.localizedString(context, R.string.update_download_failed_code, connection.responseCode))
            }
            val announcedLength = connection.contentLengthLong
            if (announcedLength > MAX_APK_BYTES) throw IOException(LanguageSettings.localizedString(context, R.string.update_file_too_large))
            val totalBytes = announcedLength.takeIf { it > 0L } ?: update.assetSize.takeIf { it > 0L } ?: -1L
            var written = 0L
            var lastReportedPercent = -1
            val digest = MessageDigest.getInstance("SHA-256")
            onProgress(0L, totalBytes)
            connection.inputStream.use { input ->
                destination.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        written += count
                        if (written > MAX_APK_BYTES) throw IOException(LanguageSettings.localizedString(context, R.string.update_file_too_large))
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                        if (totalBytes > 0L) {
                            val percent = ((written * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (percent != lastReportedPercent) {
                                onProgress(written, totalBytes)
                                lastReportedPercent = percent
                            }
                        } else if (written == count.toLong() || written % (256L * 1024L) < count) {
                            onProgress(written, totalBytes)
                        }
                    }
                }
            }
            if (update.assetSize > 0 && written != update.assetSize) {
                destination.delete()
                throw IOException(LanguageSettings.localizedString(context, R.string.update_incomplete))
            }
            if (written == 0L) throw IOException(LanguageSettings.localizedString(context, R.string.update_apk_empty))
            val actualDigest = digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
            if (update.assetSha256 != null && !actualDigest.equals(update.assetSha256, ignoreCase = true)) {
                destination.delete()
                throw IOException(LanguageSettings.localizedString(context, R.string.update_signature_unverified))
            }
            return destination
        } catch (error: Exception) {
            destination.delete()
            if (error is IOException) throw error
            throw IOException(LanguageSettings.localizedString(context, R.string.update_download_failed), error)
        } finally {
            connection.disconnect()
        }
    }

    fun validateUpdate(context: Context, apk: File, update: AppUpdate) {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val candidate = context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
            ?: throw IOException(LanguageSettings.localizedString(context, R.string.update_apk_invalid))
        if (candidate.packageName != context.packageName) {
            throw IOException(LanguageSettings.localizedString(context, R.string.update_other_app))
        }
        if (normalizedVersion(candidate.versionName.orEmpty()) != update.versionName) {
            throw IOException(LanguageSettings.localizedString(context, R.string.update_version_mismatch))
        }
        val current = context.packageManager.getPackageInfo(context.packageName, flags)
        if (versionCode(candidate) <= versionCode(current)) {
            throw IOException(LanguageSettings.localizedString(context, R.string.update_not_newer))
        }
        val candidateSignatures = signatures(candidate)
        val installedSignatures = signatures(current)
        if (candidateSignatures.isEmpty() || candidateSignatures != installedSignatures) {
            throw IOException(LanguageSettings.localizedString(context, R.string.update_signature_mismatch))
        }
    }

    private fun signatures(info: PackageInfo): List<String> {
        val signingSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        }
        return signingSignatures?.map { it.toCharsString() }?.sorted().orEmpty()
    }

    private fun versionCode(info: PackageInfo): Long = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        info.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        info.versionCode.toLong()
    }

    private fun normalizedVersion(value: String): String? {
        val clean = value.trim().removePrefix("v").removePrefix("V")
        return clean.takeIf { VERSION_PATTERN.matches(it) }
    }

    private fun compareVersions(left: String, right: String): Int {
        val leftParts = normalizedVersion(left)?.split('.')?.map(String::toInt) ?: return -1
        val rightParts = normalizedVersion(right)?.split('.')?.map(String::toInt) ?: return 1
        for (index in 0 until maxOf(leftParts.size, rightParts.size)) {
            val leftPart = leftParts.getOrElse(index) { 0 }
            val rightPart = rightParts.getOrElse(index) { 0 }
            if (leftPart != rightPart) return leftPart.compareTo(rightPart)
        }
        return 0
    }

    private val VERSION_PATTERN = Regex("\\d+(?:\\.\\d+){1,3}")
}
