// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 套用層：安裝全域未捕捉例外處理器，閃退時把裝置資訊與堆疊寫到檔案，下次開啟可一鍵回報 GitHub */
class HeliTouchApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ErrorReporter.installCrashHandler(this)
    }
}

object ErrorReporter {
    private const val TAG = "HeliTouch"
    private const val REPO = "js0935/HeliTouch"
    private const val PREFS = "error_reports"
    private const val KEY_LAST_ERROR = "last_error"

    data class Saved(val time: String, val tag: String, val message: String)

    private fun now(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

    /** 裝置／系統／App 資訊（附在 Issue 內容中，方便判斷是否為裝置不相容） */
    fun deviceInfo(ctx: Context): String {
        val version = runCatching {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        }.getOrNull() ?: "?"
        val abis = Build.SUPPORTED_ABIS?.joinToString(", ") ?: ""
        val a11y = runCatching { ActionExecutor.a11y != null }.getOrDefault(false)
        val overlay = runCatching { Settings.canDrawOverlays(ctx) }.getOrDefault(false)
        return buildString {
            appendLine("- App: HeliTouch v$version (${ctx.packageName})")
            appendLine("- Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("- Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("- ABI: $abis")
            appendLine("- Locale: ${Locale.getDefault()}")
            appendLine("- Theme/Language: ${Prefs.theme(ctx)} / ${Prefs.language(ctx)}")
            appendLine("- Accessibility connected: $a11y")
            appendLine("- Overlay permission: $overlay")
        }
    }

    /* ---------- 閃退紀錄 ---------- */

    private fun crashFile(ctx: Context) = File(ctx.filesDir, "last_crash.txt")

    fun installCrashHandler(ctx: Context) {
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val text = buildString {
                    appendLine("time: ${now()}")
                    appendLine("thread: ${thread.name}")
                    appendLine(deviceInfo(app))
                    appendLine("stacktrace:")
                    appendLine(sw.toString())
                }
                crashFile(app).writeText(text)
                Log.e(TAG, "crash saved", throwable)
            } catch (t: Throwable) {
                Log.e(TAG, "save crash failed", t)
            }
            prev?.uncaughtException(thread, throwable)
        }
    }

    fun readCrash(ctx: Context): String? {
        val f = crashFile(ctx)
        if (!f.exists()) return null
        return runCatching { f.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun clearCrash(ctx: Context) {
        runCatching { crashFile(ctx).delete() }
    }

    /* ---------- 功能錯誤紀錄（例如裝置不支援某功能） ---------- */

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun record(ctx: Context, tag: String, message: String) {
        val raw = "${now()}|$tag|${message.replace("|", "/")}"
        prefs(ctx).edit().putString(KEY_LAST_ERROR, raw).apply()
        Log.w(TAG, "error recorded [$tag] $message")
    }

    fun lastError(ctx: Context): Saved? {
        val raw = prefs(ctx).getString(KEY_LAST_ERROR, null) ?: return null
        val parts = raw.split("|", limit = 3)
        if (parts.size < 3) return null
        return Saved(parts[0], parts[1], parts[2])
    }

    fun clearLastError(ctx: Context) {
        prefs(ctx).edit().remove(KEY_LAST_ERROR).apply()
    }

    /* ---------- GitHub Issue ---------- */

    fun buildIssueUrl(title: String, body: String): String {
        val t = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
        val b = URLEncoder.encode(body, "UTF-8").replace("+", "%20")
        return "https://github.com/$REPO/issues/new?labels=bug&title=$t&body=$b"
    }

    fun openIssue(ctx: Context, title: String, body: String) {
        val url = buildIssueUrl(title, body)
        Log.d(TAG, "openIssue $url")
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (t: Throwable) {
            Log.w(TAG, "openIssue failed", t)
        }
    }

    fun openIssuesPage(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$REPO/issues"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (t: Throwable) {
            Log.w(TAG, "openIssuesPage failed", t)
        }
    }

    fun issueTitle(ctx: Context, prefix: String): String {
        val version = runCatching {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        }.getOrNull() ?: "?"
        return "$prefix HeliTouch v$version · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
    }

    fun manualReportBody(ctx: Context): String = buildString {
        appendLine("## 問題描述")
        appendLine("（請描述遇到的狀況，例如哪個功能在您的裝置上無法使用、出現什麼訊息）")
        appendLine()
        appendLine("## 重現步驟")
        appendLine("1. ")
        appendLine("2. ")
        appendLine("3. ")
        appendLine()
        appendLine("## 預期結果")
        appendLine()
        appendLine("## 實際結果")
        appendLine()
        appendLine("## 裝置資訊")
        append(deviceInfo(ctx))
        appendLine()
        appendLine("## 其他（選填）")
        appendLine("logcat：`adb logcat -s HeliTouch:V`")
    }

    fun crashReportBody(crash: String): String = buildString {
        appendLine("## 閃退紀錄")
        appendLine("```")
        appendLine(crash.trim().take(8000))
        appendLine("```")
        appendLine()
        appendLine("## 補充說明")
        appendLine("（選填：閃退前正在使用哪個功能、哪個 App）")
    }

    fun errorReportBody(saved: Saved, ctx: Context): String = buildString {
        appendLine("## 錯誤紀錄")
        appendLine("- 時間: ${saved.time}")
        appendLine("- 類型: ${saved.tag}")
        appendLine("- 訊息: ${saved.message}")
        appendLine()
        appendLine("## 裝置資訊")
        append(deviceInfo(ctx))
        appendLine()
        appendLine("## 補充說明")
        appendLine("（選填：發生時正在做什麼）")
    }
}
