package com.helitouch.pad

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log

/** 五向：中心（點擊）、上、下、左、右 */
enum class Direction { CENTER, UP, DOWN, LEFT, RIGHT }

enum class PadAction(val label: String) {
    NONE("無"),
    BACK("返回"),
    HOME("首頁"),
    RECENTS("最近任務"),
    SELECT("選擇鍵"),
    NOTIFICATIONS("通知欄"),
    QUICK_SETTINGS("快捷設定"),
    LOCK_SCREEN("鎖屏"),
    SCREENSHOT("截圖"),
    SCREEN_AWAKE("螢幕長亮"),
    QUICK_PANEL("快捷面板"),
    BT_PANEL("藍牙面板"),
    WIFI_PANEL("Wi-Fi 面板"),
    MUTE_TOGGLE("靜音切換"),
    VOL_UP("音量+"),
    VOL_DOWN("音量-"),
    BRIGHT_UP("亮度+"),
    BRIGHT_DOWN("亮度-"),
    HIDE_PAD("收起懸浮鈕"),
    OPEN_SETTINGS("系統設定")
}

object ActionExecutor {
    private const val TAG = "HeliTouch"

    @Volatile
    var a11y: QuickAccessService? = null

    /** 目前掛著懸浮球的宿主（可能來自 QuickAccessService 或 OverlayService） */
    private val host: PadHost?
        get() = PadHostHolder.current

    fun perform(ctx: Context, a: PadAction) {
        val svc = a11y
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
                    host?.toast("鎖屏需要 Android 9 以上")
                }
            }
            PadAction.SELECT -> {
                val ok = svc?.performSelect() ?: false
                Log.d(TAG, "SELECT -> $ok")
                if (!ok) host?.toast("目前沒有可選擇的項目")
            }
            PadAction.SCREENSHOT -> svc?.captureScreenshot()
            PadAction.SCREEN_AWAKE -> host?.toggleKeepScreenOn()
            PadAction.QUICK_PANEL -> host?.showQuickPanel()
            PadAction.HIDE_PAD -> host?.collapse()
            PadAction.BT_PANEL -> Panels.bluetooth(ctx)
            PadAction.WIFI_PANEL -> Panels.wifi(ctx)
            PadAction.MUTE_TOGGLE -> SystemControls.toggleMute(ctx)
            PadAction.VOL_UP -> SystemControls.volume(ctx, +1)
            PadAction.VOL_DOWN -> SystemControls.volume(ctx, -1)
            PadAction.BRIGHT_UP -> SystemControls.brightness(ctx, +16)
            PadAction.BRIGHT_DOWN -> SystemControls.brightness(ctx, -16)
            PadAction.OPEN_SETTINGS -> ctx.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun global(svc: QuickAccessService?, gid: Int, a: PadAction) {
        val ok = svc?.performGlobalAction(gid) ?: false
        Log.d(TAG, "${a.name} -> $ok")
        if (!ok) host?.toast("${a.label}失敗：無障礙未連線")
    }
}
