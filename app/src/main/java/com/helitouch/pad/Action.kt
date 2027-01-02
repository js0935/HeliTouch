// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import android.widget.Toast

enum class PadAction {
    NONE,
    BACK,
    HOME,
    RECENTS,
    SELECT,
    NOTIFICATIONS,
    QUICK_SETTINGS,
    LOCK_SCREEN,
    QUICK_PANEL,
    RADIAL_MENU,
    FLASHLIGHT,
    SCREENSHOT,
    SCREEN_RECORD,
    OPEN_APP,
    MEDIA_PLAY_PAUSE,
    MEDIA_NEXT,
    MEDIA_PREV,
    AUTO_ROTATE,
    AUTO_BRIGHTNESS,
    VOL_UP,
    VOL_DOWN,
    MUTE_TOGGLE,
    BRIGHT_UP,
    BRIGHT_DOWN,
    SCREEN_AWAKE,
    BT_PANEL,
    WIFI_PANEL,
    SPLIT_SCREEN,
    POWER_DIALOG,
    OPEN_SETTINGS,
    OPEN_APP_SETTINGS,
    HIDE_PAD
}

/** 全域小狀態：設定頁是否在前景（用來分辨自己的懸浮視窗事件） */
object AppState {
    @Volatile
    var mainVisible: Boolean = false
}

object ActionExecutor {
    private const val TAG = "HeliTouch"

    @Volatile
    var a11y: QuickAccessService? = null

    /** 目前掛著懸浮球的宿主（可能來自 QuickAccessService 或 OverlayService） */
    private val host: PadHost?
        get() = PadHostHolder.current

    private fun say(ctx: Context, msg: String) {
        val h = host
        if (h != null) h.toast(msg) else Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    fun perform(ctx: Context, a: PadAction) {
        val svc = a11y
        Log.d(TAG, "perform $a")
        when (a) {
            PadAction.NONE -> {}
            PadAction.BACK -> global(svc, AccessibilityService.GLOBAL_ACTION_BACK, a)
            PadAction.HOME -> global(svc, AccessibilityService.GLOBAL_ACTION_HOME, a)
            PadAction.RECENTS -> global(svc, AccessibilityService.GLOBAL_ACTION_RECENTS, a)
            PadAction.NOTIFICATIONS -> global(svc, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, a)
            PadAction.QUICK_SETTINGS -> global(svc, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, a)
            PadAction.LOCK_SCREEN -> {
                if (Build.VERSION.SDK_INT >= 28) {
                    global(svc, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, a)
                } else {
                    say(ctx, tr(ctx, "鎖屏需要 Android 9 以上", "Lock screen needs Android 9+", "锁屏需要 Android 9 以上"))
                }
            }
            PadAction.SPLIT_SCREEN -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    global(svc, AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN, a)
                } else {
                    say(ctx, tr(ctx, "分割畫面需要 Android 12 以上", "Split screen needs Android 12+", "分屏需要 Android 12 以上"))
                }
            }
            PadAction.POWER_DIALOG -> {
                if (Build.VERSION.SDK_INT >= 31) {
                    global(svc, AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, a)
                } else {
                    say(ctx, tr(ctx, "電源選單需要 Android 12 以上", "Power menu needs Android 12+", "电源菜单需要 Android 12 以上"))
                }
            }
            PadAction.SELECT -> {
                val ok = svc?.performSelect() ?: false
                Log.d(TAG, "SELECT -> $ok")
                if (!ok) say(ctx, tr(ctx, "目前沒有可選擇的項目", "Nothing to select", "当前没有可选择的项目"))
            }
            PadAction.SCREENSHOT -> svc?.captureScreenshot()
            PadAction.SCREEN_AWAKE -> host?.toggleKeepScreenOn()
            PadAction.QUICK_PANEL -> host?.showQuickPanel()
            PadAction.RADIAL_MENU -> host?.showRadialMenu()
            PadAction.HIDE_PAD -> host?.collapse()
            PadAction.BT_PANEL -> Panels.bluetooth(ctx)
            PadAction.WIFI_PANEL -> Panels.wifi(ctx)
            PadAction.MUTE_TOGGLE -> SystemControls.toggleMute(ctx)
            PadAction.VOL_UP -> SystemControls.volume(ctx, +1)
            PadAction.VOL_DOWN -> SystemControls.volume(ctx, -1)
            PadAction.BRIGHT_UP -> SystemControls.brightness(ctx, +16)
            PadAction.BRIGHT_DOWN -> SystemControls.brightness(ctx, -16)
            PadAction.FLASHLIGHT -> SystemControls.toggleFlashlight(ctx)
            PadAction.MEDIA_PLAY_PAUSE -> SystemControls.mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            PadAction.MEDIA_NEXT -> SystemControls.mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_NEXT)
            PadAction.MEDIA_PREV -> SystemControls.mediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            PadAction.AUTO_ROTATE -> SystemControls.toggleAutoRotate(ctx)
            PadAction.AUTO_BRIGHTNESS -> SystemControls.toggleAutoBrightness(ctx)
            PadAction.SCREEN_RECORD -> ScreenRecordService.toggle(ctx)
            PadAction.OPEN_APP -> openTargetApp(ctx)
            PadAction.OPEN_SETTINGS -> ctx.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            PadAction.OPEN_APP_SETTINGS -> ctx.startActivity(
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun openTargetApp(ctx: Context) {
        val pkg = Prefs.targetApp(ctx)
        if (pkg.isNullOrEmpty()) {
            say(ctx, tr(ctx, "尚未選擇 App，請到設定挑選", "No app selected — pick one in settings", "尚未选择应用，请到设置挑选"))
            return
        }
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) {
            say(ctx, tr(ctx, "找不到指定的 App", "Selected app not found", "找不到指定的应用"))
            return
        }
        ctx.startActivity(
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        )
    }

    private fun global(svc: QuickAccessService?, gid: Int, a: PadAction) {
        val ok = svc?.performGlobalAction(gid) ?: false
        Log.d(TAG, "${a.name} -> $ok")
        if (!ok) {
            val c = svc ?: return
            ErrorReporter.record(c, "action", "${a.name} failed: accessibility not connected")
            val msg = tr(c, "${a.label(c)}失敗：無障礙未連線", "${a.label(c)} failed: accessibility not connected", "${a.label(c)}失败：无障碍未连接")
            val h = host
            if (h != null) h.toast(msg) else Toast.makeText(c, msg, Toast.LENGTH_SHORT).show()
        }
    }
}
