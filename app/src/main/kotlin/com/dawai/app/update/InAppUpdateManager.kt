package com.dawai.app.update

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import com.dawai.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class RemoteUpdateMetadata(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val headlineAr: String = "ما الجديد في تحديث «دوائي»",
    val releaseNotesAr: List<String> = emptyList()
)

sealed interface InAppUpdateState {
    data object UpToDate : InAppUpdateState
    data object Checking : InAppUpdateState
    data class Available(val metadata: RemoteUpdateMetadata) : InAppUpdateState
    data class Downloading(val metadata: RemoteUpdateMetadata, val progressPercent: Int) : InAppUpdateState
    data class ReadyToInstall(
        val metadata: RemoteUpdateMetadata,
        val apkFilePath: String?,
        val isPlayUpdate: Boolean = false
    ) : InAppUpdateState
    data class Error(
        val messageArabic: String,
        val retryMetadata: RemoteUpdateMetadata? = null
    ) : InAppUpdateState
}

object UpdateMetadataParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parseVersionJson(rawJson: String): RemoteUpdateMetadata? {
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
        val versionCode = root["versionCode"]?.jsonPrimitive?.intOrNull ?: return null
        if (versionCode <= 0) return null

        val versionName = root["versionName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: "1.$versionCode"
        val apkUrl = root["apkUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: "https://github.com/Elamin75/Dawai/releases/download/v$versionCode/Dawai.apk"
        val headlineAr = root["headlineAr"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: "ما الجديد في تحديث «دوائي»"

        val notesElement = root["releaseNotesAr"] ?: root["ar"]
        val notes = notesElement?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
            ?: emptyList()

        return RemoteUpdateMetadata(
            versionCode = versionCode,
            versionName = versionName,
            apkUrl = apkUrl,
            headlineAr = headlineAr,
            releaseNotesAr = notes
        )
    }

    fun parseGitHubLatestReleaseJson(rawJson: String): RemoteUpdateMetadata? {
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
        val tagName = root["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val versionCode = Regex("""\d+""").find(tagName)?.value?.toIntOrNull() ?: return null
        if (versionCode <= 0) return null

        val assets = root["assets"]?.jsonArray
        val apkUrl = assets
            ?.mapNotNull { it.jsonObject }
            ?.firstOrNull { obj ->
                val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                name.equals("Dawai.apk", ignoreCase = true) || name.endsWith(".apk", ignoreCase = true)
            }
            ?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
            ?: "https://github.com/Elamin75/Dawai/releases/download/v$versionCode/Dawai.apk"

        return RemoteUpdateMetadata(
            versionCode = versionCode,
            versionName = "1.$versionCode",
            apkUrl = apkUrl,
            headlineAr = "تحديث جديد لتطبيق «دوائي» (v1.$versionCode)",
            releaseNotesAr = listOf("تحسينات جديدة وإصلاحات في الأداء والاستقرار.")
        )
    }

    fun parseBundledReleaseNotes(context: Context): Pair<String, List<String>> {
        return runCatching {
            val raw = context.assets.open("release_notes.json").bufferedReader().use { it.readText() }
            val root = json.parseToJsonElement(raw).jsonObject
            val headline = root["headlineAr"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "ما الجديد في تحديث «دوائي»"
            val bullets = root["ar"]?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
                ?: emptyList()
            headline to bullets
        }.getOrElse {
            "ما الجديد في تحديث «دوائي»" to listOf(
                "قراءة الوصفات الطبية بالكاميرا المدمجة وضبط التنبيهات الصوتية لجميع أفراد العائلة."
            )
        }
    }
}

class DawaiUpdateController {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun isGooglePlayInstall(context: Context): Boolean {
        if (BuildConfig.IS_PLAY_BUNDLE) return true
        return runCatching {
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName)
            }
            installer == "com.android.vending" || installer == "com.google.android.feedback"
        }.getOrDefault(false)
    }

    fun getInstalledVersionCode(context: Context): Int {
        return runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                info.versionCode
            }
        }.getOrDefault(BuildConfig.VERSION_CODE)
    }

    fun getInstalledVersionName(context: Context): String {
        return runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: BuildConfig.VERSION_NAME
    }

    suspend fun fetchLatestReleaseMetadata(): RemoteUpdateMetadata? = withContext(Dispatchers.IO) {
        // 1. Primary: Zero-rate-limit version.json asset hosted on latest GitHub Release
        fetchUrlText("$VERSION_JSON_URL?t=${System.currentTimeMillis()}")?.let { body ->
            UpdateMetadataParser.parseVersionJson(body)?.let { return@withContext it }
        }
        // 2. Fallback: GitHub public latest release API (handles releases created before version.json existed)
        fetchUrlText(GITHUB_LATEST_RELEASE_API)?.let { body ->
            UpdateMetadataParser.parseGitHubLatestReleaseJson(body)?.let { return@withContext it }
        }
        null
    }

    fun findCachedValidApk(context: Context, versionCode: Int): File? {
        val file = targetApkFile(context, versionCode)
        return if (hasValidApkHeader(file)) file else null
    }

    suspend fun downloadApk(
        context: Context,
        metadata: RemoteUpdateMetadata,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val finalFile = targetApkFile(context, metadata.versionCode)
        if (hasValidApkHeader(finalFile)) {
            onProgress(100)
            return@withContext finalFile
        }

        val partFile = File(updatesDir, "Dawai-v${metadata.versionCode}.apk.part")
        if (partFile.exists()) partFile.delete()

        val request = Request.Builder()
            .url(metadata.apkUrl)
            .header("User-Agent", "Dawai-Android/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("تعذر تنزيل ملف التحديث (رمز ${response.code}).")
            }
            val body = response.body ?: throw IllegalStateException("ملف التحديث غير متاح حالياً.")
            val totalBytes = body.contentLength()
            var downloadedBytes = 0L
            var lastReportedPct = -1

            body.byteStream().use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
        }

        if (!hasValidApkHeader(partFile)) {
            partFile.delete()
            throw IllegalStateException("ملف التحديث الذي تم تنزيله غير مكتمل. يرجى المحاولة مجدداً.")
        }

        // Remove stale older APKs to keep cache tidy
        updatesDir.listFiles()?.forEach { f ->
            if (f != partFile && f.name.startsWith("Dawai-v")) {
                runCatching { f.delete() }
            }
        }

        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
        }
        onProgress(100)
        finalFile
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    }

    fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun targetApkFile(context: Context, versionCode: Int): File {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        return File(updatesDir, "Dawai-v$versionCode.apk")
    }

    private fun hasValidApkHeader(file: File): Boolean {
        if (!file.exists() || file.length() < MIN_VALID_APK_BYTES) return false
        return runCatching {
            val header = ByteArray(4)
            FileInputStream(file).use { fis ->
                fis.read(header) == 4 &&
                    header[0] == 0x50.toByte() && // 'P'
                    header[1] == 0x4B.toByte() && // 'K'
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    private fun fetchUrlText(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Dawai-Android/${BuildConfig.VERSION_NAME}")
            .header("Accept", "application/json")
            .build()
        return runCatching {
            client.newCall(request).execute().use { res ->
                if (res.isSuccessful) res.body?.string() else null
            }
        }.getOrNull()
    }

    companion object {
        const val VERSION_JSON_URL = "https://github.com/Elamin75/Dawai/releases/latest/download/version.json"
        const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/Elamin75/Dawai/releases/latest"
        private const val MIN_VALID_APK_BYTES = 500_000L
    }
}
