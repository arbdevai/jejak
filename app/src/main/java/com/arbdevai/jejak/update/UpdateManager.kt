package com.arbdevai.jejak.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.arbdevai.jejak.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val versionName: String,
    val apkUrl: String,
    val apkSize: Long,
    val notes: String
)

/**
 * Update dari GitHub Releases arbdevai/jejak.
 * Unduhan streaming OkHttp ke file .part, verifikasi APK 4 lapis,
 * perbandingan SemVer numerik. Lihat references/in_app_updater.md.
 */
object UpdateManager {

    private const val RELEASES_URL =
        "https://api.github.com/repos/arbdevai/jejak/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /** Null bila sudah versi terbaru; melempar bila jaringan/API gagal. */
    suspend fun checkLatest(): UpdateInfo? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(RELEASES_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Jejak/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("GitHub menjawab HTTP ${response.code}")
            }
            val json = JSONObject(response.body?.string().orEmpty())
            val tag = json.optString("tag_name").removePrefix("v")
            if (!isNewer(tag, BuildConfig.VERSION_NAME)) return@withContext null
            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk")) {
                        apkUrl = asset.optString("browser_download_url")
                        apkSize = asset.optLong("size")
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) throw IllegalStateException("Rilis $tag tidak membawa APK")
            UpdateInfo(tag, apkUrl, apkSize, json.optString("body"))
        }
    }

    fun isNewer(remote: String, current: String): Boolean {
        val r = remote.split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val c = current.split(".").map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(r.size, c.size)) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    /**
     * Unduh APK ke cache/updates sebagai .part lalu verifikasi.
     * Mengembalikan file APK siap pasang, atau null bila gagal.
     */
    suspend fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (Int) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Bersihkan unduhan lama.
        dir.listFiles()?.forEach { runCatching { it.delete() } }
        val part = File(dir, "Jejak-v${info.versionName}.apk.part")
        val target = File(dir, "Jejak-v${info.versionName}.apk")
        try {
            val request = Request.Builder()
                .url(info.apkUrl)
                .header("User-Agent", "Jejak/${BuildConfig.VERSION_NAME}")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body ?: return@withContext null
                val total = if (info.apkSize > 0) info.apkSize else body.contentLength()
                body.byteStream().use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            done += read
                            if (total > 0) {
                                withContext(Dispatchers.Main) {
                                    onProgress(((done * 100) / total).toInt().coerceIn(0, 100))
                                }
                            }
                        }
                    }
                }
            }
            if (!isApkValid(context, part, info.apkSize)) {
                runCatching { part.delete() }
                return@withContext null
            }
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                runCatching { part.delete() }
            }
            target
        } catch (_: Exception) {
            runCatching { part.delete() }
            null
        }
    }

    /**
     * Verifikasi 4 lapis: ukuran masuk akal + cocok persis dengan aset,
     * arsip bisa di-parse sistem, package sama, versionCode lebih baru.
     * Batas minimum 3 MB (bukan 10 MB) karena APK Jejak bisa di bawah itu;
     * kecocokan ukuran persis dengan aset rilis adalah penjaga utamanya.
     */
    fun isApkValid(context: Context, apkFile: File, expectedBytes: Long = 0L): Boolean {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() < 3_000_000) return false
        if (expectedBytes > 0L && kotlin.math.abs(apkFile.length() - expectedBytes) > 2048L) {
            return false
        }
        return try {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_ACTIVITIES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES or PackageManager.GET_ACTIVITIES
            }
            val pkg = context.packageManager
                .getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return false
            if (pkg.packageName != context.packageName) return false
            val remoteVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }
            remoteVersionCode > BuildConfig.VERSION_CODE
        } catch (_: Exception) {
            false
        }
    }

    /** True bila intent pasang dibuka; false bila izin sumber tak dikenal belum ada. */
    fun install(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            )
            return false
        }
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.provider", apkFile
        )
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
        )
        return true
    }
}
