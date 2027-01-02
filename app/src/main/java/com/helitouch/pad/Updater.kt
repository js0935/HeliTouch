// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** GitHub Releases 更新檢查與 APK 下載／安裝 */
object Updater {
    private const val TAG = "HeliTouch"
    private const val API_LATEST =
        "https://api.github.com/repos/js0935/HeliTouch/releases/latest"

    data class ReleaseInfo(
        val tag: String,
        val version: String,
        val name: String,
        val notes: String,
        val htmlUrl: String,
        val apkUrl: String?,
        val apkName: String?,
        val apkSize: Long
    )

    fun currentVersion(ctx: Context): String {
        return try {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0.0.0"
        } catch (t: Throwable) {
            "0.0.0"
        }
    }

    private fun normalize(v: String): List<Int> =
        v.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+')
            .split('.').map { it.toIntOrNull() ?: 0 }

    /** latest 是否比 current 新 */
    fun isNewer(latest: String, current: String): Boolean {
        val a = normalize(latest)
        val b = normalize(current)
        val n = maxOf(a.size, b.size)
        for (i in 0 until n) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    suspend fun fetchLatest(): ReleaseInfo = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(API_LATEST).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "HeliTouch-Android")
            }
            val code = conn.responseCode
            if (code != 200) throw IOException("GitHub API HTTP $code")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val o = JSONObject(body)
            val tag = o.optString("tag_name", "").trim()
            val name = o.optString("name", tag)
            val notes = o.optString("body", "")
            val html = o.optString("html_url", "")
            var apkUrl: String? = null
            var apkName: String? = null
            var apkSize = 0L
            val assets = o.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val an = a.optString("name", "")
                    if (an.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", null)
                        apkName = an
                        apkSize = a.optLong("size", 0L)
                        break
                    }
                }
            }
            Log.d(TAG, "latest release tag=$tag apk=$apkName size=$apkSize url=$apkUrl")
            ReleaseInfo(
                tag = tag,
                version = tag.removePrefix("v").removePrefix("V"),
                name = name,
                notes = notes,
                htmlUrl = html,
                apkUrl = apkUrl,
                apkName = apkName,
                apkSize = apkSize
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun updateFile(ctx: Context): File {
        val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: ctx.filesDir
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "HeliTouch-update.apk")
    }

    /** 下載 APK 到 App 專屬 Download 資料夾，回傳檔案；onProgress 為 0..100（未知大小時為 -1） */
    suspend fun download(
        ctx: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val out = updateFile(ctx)
        if (out.exists()) out.delete()
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HeliTouch-Android")
                setRequestProperty("Accept", "application/octet-stream")
            }
            val code = conn.responseCode
            if (code != 200) throw IOException("download HTTP $code")
            val total = conn.contentLengthLong
            var done = 0L
            var lastPct = -2
            conn.inputStream.use { input ->
                out.outputStream().use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        done += n
                        val pct = if (total > 0) ((done * 100) / total).toInt() else -1
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(pct)
                        }
                    }
                    output.flush()
                }
            }
            Log.d(TAG, "update downloaded $done bytes -> ${out.absolutePath}")
            out
        } catch (t: Throwable) {
            try { out.delete() } catch (_: Throwable) {}
            throw t
        } finally {
            conn?.disconnect()
        }
    }

    fun canInstall(ctx: Context): Boolean {
        return try {
            ctx.packageManager.canRequestPackageInstalls()
        } catch (t: Throwable) {
            true
        }
    }

    fun openInstallPermissionSettings(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${ctx.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (t: Throwable) {
            Log.w(TAG, "open install settings failed", t)
            ctx.startActivity(
                Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** 啟動系統安裝畫面 */
    fun install(ctx: Context, file: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val i = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(i)
    }

    fun openReleasePage(ctx: Context, url: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (t: Throwable) {
            Log.w(TAG, "open release page failed", t)
        }
    }
}
