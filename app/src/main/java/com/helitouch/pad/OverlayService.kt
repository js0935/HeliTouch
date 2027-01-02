// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.WindowManager

/**
 * 只負責「前景服務 + 保活」。
 * 懸浮球優先由 QuickAccessService 以 TYPE_ACCESSIBILITY_OVERLAY 掛上（免懸浮窗權限）；
 * 只有在無障礙沒開、且使用者有給懸浮窗權限時，才由這裡用 TYPE_APPLICATION_OVERLAY 補上。
 */
class OverlayService : Service() {

    private var host: PadHost? = null

    override fun onCreate() {
        super.onCreate()
        running = true

        // 先滿足 startForegroundService 的 5 秒規則
        startForegroundCompat()

        if (PadHostHolder.current != null) {
            Log.d(TAG, "pad already hosted by a11y service, skip")
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            Log.d(TAG, "no overlay permission, OverlayService 只提供前景通知")
            return
        }

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val h = PadHost(this, wm, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
        if (h.attach()) {
            host = h
            PadHostHolder.current = h
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_RESET_POSITION) {
            PadHostHolder.current?.resetPosition()
        }
        return START_STICKY
    }

    private fun startForegroundCompat() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "HeliTouch", NotificationManager.IMPORTANCE_LOW)
        )
        val n: Notification = Notification.Builder(this, CHANNEL)
            .setContentTitle(tr(this, "HeliTouch 運行中", "HeliTouch running", "HeliTouch 运行中"))
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    override fun onDestroy() {
        running = false
        // 停止服務時一併移除前景通知，避免通知列留下孤兒通知
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (host != null && PadHostHolder.current === host) {
            PadHostHolder.current = null
        }
        host?.detach()
        host = null
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        host?.onConfigurationChanged()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val TAG = "HeliTouch"
        const val ACTION_RESET_POSITION = "com.helitouch.pad.RESET_POSITION"
        private const val CHANNEL = "heli_pad"
        private const val NOTIF_ID = 1

        /** 前景服務是否在跑（避免在設定頁主執行緒呼叫 getRunningServices 造成卡頓） */
        @Volatile
        var running: Boolean = false
    }
}
