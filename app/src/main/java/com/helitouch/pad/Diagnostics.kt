package com.helitouch.pad

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

object Diagnostics {

    data class Check(val name: String, val ok: Boolean, val detail: String)

    fun run(ctx: Context): List<Check> {
        val out = ArrayList<Check>()

        // 閘門 1：懸浮窗權限
        val overlayOk = Settings.canDrawOverlays(ctx)
        out += Check("SYSTEM_ALERT_WINDOW", overlayOk, "canDrawOverlays=$overlayOk")

        // 閘門 2：無障礙「設定值」是否 enabled
        val want = ComponentName(ctx, QuickAccessService::class.java).flattenToString()
        val enabledStr = Settings.Secure.getString(
            ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        val inSettings = enabledStr.split(':').any { it.equals(want, true) }
        out += Check(
            "無障礙(設定值)", inSettings,
            if (inSettings) "enabled" else "not in ENABLED_ACCESSIBILITY_SERVICES"
        )

        // 閘門 3：無障礙「實例」是否真的連線（最關鍵）
        val live = ActionExecutor.a11y != null
        out += Check(
            "無障礙(實例)", live,
            if (live) "connected" else "null → performGlobalAction 全部靜默 no-op"
        )

        // 閘門 4：前景服務是否在跑
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val svc = am.getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == OverlayService::class.java.name }
        out += Check("OverlayService", svc, if (svc) "running" else "not running")

        // 閘門 5：通知權限（Android 13+）
        val notif = if (Build.VERSION.SDK_INT >= 33) {
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        out += Check("POST_NOTIFICATIONS", notif, "")

        return out
    }
}
