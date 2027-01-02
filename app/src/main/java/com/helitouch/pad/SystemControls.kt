// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.widget.Toast

object SystemControls {
    private const val TAG = "HeliTouch"

    private fun say(ctx: Context, msg: String) {
        val h = PadHostHolder.current
        if (h != null) h.toast(msg) else Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    private fun openWriteSettings(ctx: Context) {
        ctx.startActivity(
            Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${ctx.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun toggleMute(ctx: Context) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try {
            val before = am.ringerMode
            val target =
                if (before == AudioManager.RINGER_MODE_NORMAL) AudioManager.RINGER_MODE_SILENT
                else AudioManager.RINGER_MODE_NORMAL
            am.ringerMode = target
            Log.d(TAG, "MUTE_TOGGLE ringerMode $before -> ${am.ringerMode}")
        } catch (e: SecurityException) {
            Log.e(TAG, "MUTE_TOGGLE denied (need ACCESS_NOTIFICATION_POLICY)", e)
            say(ctx, tr(ctx, "請先允許「勿擾模式存取權」", "Allow Do Not Disturb access first", "请先允许“勿扰模式访问权限”"))
            ctx.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun volume(ctx: Context, delta: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (delta > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        Log.d(TAG, "VOLUME delta=$delta -> ${am.getStreamVolume(AudioManager.STREAM_MUSIC)}")
    }

    fun brightness(ctx: Context, delta: Int) {
        if (!Settings.System.canWrite(ctx)) {
            Log.e(TAG, "BRIGHTNESS denied (need WRITE_SETTINGS)")
            say(ctx, tr(ctx, "請先允許「修改系統設定」", "Allow modifying system settings first", "请先允许“修改系统设置”"))
            openWriteSettings(ctx)
            return
        }
        val cur = Settings.System.getInt(
            ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128
        )
        val next = (cur + delta).coerceIn(0, 255)
        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, next)
        Log.d(TAG, "BRIGHTNESS $cur -> $next")
    }

    /* ---------- 手電筒（CameraManager.setTorchMode，免 CAMERA 權限） ---------- */

    private var torchManager: CameraManager? = null
    private var torchId: String? = null
    private var torchOn = false
    private var torchSynced = false
    private var torchPending = false
    private var torchAppCtx: Context? = null
    private var torchCallback: CameraManager.TorchCallback? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun toggleFlashlight(ctx: Context) {
        val app = ctx.applicationContext
        if (torchManager == null) {
            val cm = app.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val id = try {
                cm?.cameraIdList?.firstOrNull { cid ->
                    cm.getCameraCharacteristics(cid).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
            } catch (t: Throwable) {
                Log.w(TAG, "camera enumerate failed", t); null
            }
            if (cm == null || id == null) {
                ErrorReporter.record(app, "flashlight", "device has no flash unit")
                say(app, tr(app, "此裝置沒有閃光燈", "No flashlight on this device", "此设备没有闪光灯"))
                return
            }
            torchManager = cm
            torchId = id
            torchAppCtx = app
            val cb = object : CameraManager.TorchCallback() {
                override fun onTorchModeUnavailable(cameraId: String) {
                    if (cameraId != torchId) return
                    torchSynced = true
                    torchOn = false
                    if (torchPending) {
                        torchPending = false
                        ErrorReporter.record(app, "flashlight", "torch mode unavailable (camera in use or unsupported)")
                        say(app, tr(app, "手電筒目前不可用", "Flashlight unavailable", "手电筒当前不可用"))
                    }
                }

                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId != torchId) return
                    torchOn = enabled
                    torchSynced = true
                    if (torchPending) {
                        torchPending = false
                        doToggleTorch()
                    }
                }
            }
            torchCallback = cb
            try {
                cm.registerTorchCallback(cb, mainHandler)
            } catch (t: Throwable) {
                Log.e(TAG, "registerTorchCallback failed", t)
                say(app, tr(app, "手電筒切換失敗", "Flashlight failed", "手电筒切换失败"))
                return
            }
        }
        if (!torchSynced) {
            torchPending = true
            // 保險：若系統一直沒回呼，稍後直接切換
            mainHandler.postDelayed({ if (torchPending && torchAppCtx != null) { torchPending = false; doToggleTorch() } }, 350L)
            return
        }
        doToggleTorch()
    }

    private fun doToggleTorch() {
        val cm = torchManager ?: return
        val id = torchId ?: return
        val ctx = torchAppCtx ?: return
        val next = !torchOn
        try {
            cm.setTorchMode(id, next)
            torchOn = next
            Log.d(TAG, "FLASHLIGHT $next")
            say(ctx, if (next) tr(ctx, "手電筒：開", "Flashlight: ON", "手电筒：开")
            else tr(ctx, "手電筒：關", "Flashlight: OFF", "手电筒：关"))
        } catch (t: Throwable) {
            Log.e(TAG, "FLASHLIGHT failed", t)
            ErrorReporter.record(ctx, "flashlight", "setTorchMode failed: ${t.javaClass.simpleName}: ${t.message}")
            say(ctx, tr(ctx, "手電筒切換失敗", "Flashlight failed", "手电筒切换失败"))
        }
    }

    /* ---------- 媒體控制 ---------- */

    fun mediaKey(ctx: Context, keyCode: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try {
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            Log.d(TAG, "MEDIA key=$keyCode")
        } catch (t: Throwable) {
            Log.e(TAG, "MEDIA key=$keyCode failed", t)
        }
    }

    /* ---------- 自動旋轉／自動亮度 ---------- */

    fun toggleAutoRotate(ctx: Context) {
        if (!Settings.System.canWrite(ctx)) {
            say(ctx, tr(ctx, "請先允許「修改系統設定」", "Allow modifying system settings first", "请先允许“修改系统设置”"))
            openWriteSettings(ctx)
            return
        }
        val cr = ctx.contentResolver
        val cur = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
        val next = if (cur == 1) 0 else 1
        val ok = Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, next)
        Log.d(TAG, "AUTO_ROTATE $cur -> $next ok=$ok")
        say(
            ctx,
            when {
                !ok -> tr(ctx, "自動旋轉切換失敗", "Auto-rotate toggle failed", "自动旋转切换失败")
                next == 1 -> tr(ctx, "自動旋轉：開", "Auto-rotate: ON", "自动旋转：开")
                else -> tr(ctx, "自動旋轉：關", "Auto-rotate: OFF", "自动旋转：关")
            }
        )
    }

    fun toggleAutoBrightness(ctx: Context) {
        if (!Settings.System.canWrite(ctx)) {
            say(ctx, tr(ctx, "請先允許「修改系統設定」", "Allow modifying system settings first", "请先允许“修改系统设置”"))
            openWriteSettings(ctx)
            return
        }
        val cr = ctx.contentResolver
        val autoMode = 1
        val manualMode = 0
        val cur = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, manualMode)
        val next = if (cur == autoMode) manualMode else autoMode
        val ok = Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, next)
        Log.d(TAG, "AUTO_BRIGHTNESS $cur -> $next ok=$ok")
        say(
            ctx,
            when {
                !ok -> tr(ctx, "自動亮度切換失敗", "Auto-brightness toggle failed", "自动亮度切换失败")
                next == autoMode ->
                    tr(ctx, "自動亮度：開", "Auto-brightness: ON", "自动亮度：开")
                else -> tr(ctx, "自動亮度：關", "Auto-brightness: OFF", "自动亮度：关")
            }
        )
    }
}
