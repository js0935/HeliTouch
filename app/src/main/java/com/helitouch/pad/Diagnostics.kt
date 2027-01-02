// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

object Diagnostics {

    data class Check(val id: String, val name: String, val ok: Boolean, val detail: String)

    fun run(ctx: Context): List<Check> {
        val t0 = android.os.SystemClock.uptimeMillis()
        val out = ArrayList<Check>()

        // 閘門 1：懸浮窗權限
        val overlayOk = Settings.canDrawOverlays(ctx)
        out += Check(
            "overlay",
            tr(ctx, "懸浮窗權限", "Overlay permission", "悬浮窗权限"),
            overlayOk,
            tr(
                ctx,
                if (overlayOk) "已允許繪製懸浮窗" else "未允許繪製懸浮窗",
                if (overlayOk) "overlay allowed" else "overlay not allowed",
                if (overlayOk) "已允许绘制悬浮窗" else "未允许绘制悬浮窗"
            )
        )

        // 閘門 2：無障礙「設定值」是否 enabled
        val want = ComponentName(ctx, QuickAccessService::class.java).flattenToString()
        val enabledStr = Settings.Secure.getString(
            ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        val inSettings = enabledStr.split(':').any { it.equals(want, true) }
        out += Check(
            "a11y_setting",
            tr(ctx, "無障礙服務（設定值）", "Accessibility service (setting)", "无障碍服务（设置值）"),
            inSettings,
            tr(
                ctx,
                if (inSettings) "已啟用" else "未出現在已啟用的無障礙服務清單",
                if (inSettings) "enabled" else "not in enabled accessibility services",
                if (inSettings) "已启用" else "未出现在已启用的无障碍服务列表"
            )
        )

        // 閘門 3：無障礙「實例」是否真的連線（最關鍵）
        val live = ActionExecutor.a11y != null
        out += Check(
            "a11y_conn",
            tr(ctx, "無障礙服務（連線）", "Accessibility service (connection)", "无障碍服务（连接）"),
            live,
            tr(
                ctx,
                if (live) "已連線" else "未連線，全域動作與截圖都不會有反應",
                if (live) "connected" else "not connected — global actions and screenshots will do nothing",
                if (live) "已连接" else "未连接，全局动作与截图都不会有反应"
            )
        )

        // 閘門 4：懸浮球是否有服務在提供（前景服務或無障礙服務其一即可）
        val svc = OverlayService.running
        val hasHost = svc || live
        out += Check(
            "host",
            tr(ctx, "懸浮球服務", "Pad host service", "悬浮球服务"),
            hasHost,
            when {
                svc -> tr(ctx, "前景服務執行中", "foreground service running", "前台服务运行中")
                live -> tr(ctx, "由無障礙服務提供", "provided by the accessibility service", "由无障碍服务提供")
                else -> tr(ctx, "未執行", "not running", "未运行")
            }
        )

        // 閘門 5：通知權限（Android 13+）
        val notif = if (Build.VERSION.SDK_INT >= 33) {
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        out += Check(
            "notif",
            tr(ctx, "通知權限", "Notification permission", "通知权限"),
            notif,
            tr(
                ctx,
                if (notif) "已授權" else "未授權（錄影通知與前景服務需要）",
                if (notif) "granted" else "not granted (needed for the recording notification and foreground service)",
                if (notif) "已授权" else "未授权（录屏通知与前台服务需要）"
            )
        )

        // 閘門 6：修改系統設定（亮度／自動旋轉／自動亮度）
        val writeOk = Settings.System.canWrite(ctx)
        out += Check(
            "write_settings",
            tr(ctx, "修改系統設定", "Modify system settings", "修改系统设置"),
            writeOk,
            tr(
                ctx,
                if (writeOk) "已允許" else "未允許（亮度與自動旋轉需要）",
                if (writeOk) "allowed" else "not allowed (needed for brightness and auto-rotate)",
                if (writeOk) "已允许" else "未允许（亮度与自动旋转需要）"
            )
        )

        // 閘門 7：勿擾模式存取權（靜音切換）
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val dndOk = nm.isNotificationPolicyAccessGranted
        out += Check(
            "dnd",
            tr(ctx, "勿擾模式存取權", "Do Not Disturb access", "勿扰模式访问权限"),
            dndOk,
            tr(
                ctx,
                if (dndOk) "已允許" else "未允許（靜音切換需要）",
                if (dndOk) "allowed" else "not allowed (needed for mute toggle)",
                if (dndOk) "已允许" else "未允许（静音切换需要）"
            )
        )

        android.util.Log.d("HeliTouch", "Diagnostics.run ${out.size} checks in ${android.os.SystemClock.uptimeMillis() - t0}ms")
        return out
    }
}
