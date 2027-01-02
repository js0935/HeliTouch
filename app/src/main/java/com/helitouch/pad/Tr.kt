// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context

/** 依語言設定（zh-TW / en / zh-CN）挑字串；未設定時用繁體中文 */
fun tr(ctx: Context, tw: String, en: String, cn: String): String =
    when (Prefs.language(ctx)) {
        "en" -> en
        "zh-CN" -> cn
        else -> tw
    }

fun PadAction.label(ctx: Context): String {
    val lang = Prefs.language(ctx)
    fun p(tw: String, en: String, cn: String) = when (lang) {
        "en" -> en; "zh-CN" -> cn; else -> tw
    }
    return when (this) {
        PadAction.NONE -> p("無", "None", "无")
        PadAction.BACK -> p("返回", "Back", "返回")
        PadAction.HOME -> p("首頁", "Home", "主页")
        PadAction.RECENTS -> p("最近任務", "Recents", "最近任务")
        PadAction.SELECT -> p("選擇鍵", "Select", "选择键")
        PadAction.NOTIFICATIONS -> p("通知欄", "Notifications", "通知栏")
        PadAction.QUICK_SETTINGS -> p("快捷設定", "Quick settings", "快捷设置")
        PadAction.LOCK_SCREEN -> p("鎖屏", "Lock screen", "锁屏")
        PadAction.QUICK_PANEL -> p("快捷面板", "Quick panel", "快捷面板")
        PadAction.RADIAL_MENU -> p("徑向選單", "Radial menu", "径向菜单")
        PadAction.FLASHLIGHT -> p("手電筒", "Flashlight", "手电筒")
        PadAction.SCREENSHOT -> p("截圖", "Screenshot", "截图")
        PadAction.SCREEN_RECORD -> p("螢幕錄影", "Screen record", "屏幕录制")
        PadAction.OPEN_APP -> p("開啟 App", "Open app", "打开应用")
        PadAction.MEDIA_PLAY_PAUSE -> p("播放／暫停", "Play / Pause", "播放/暂停")
        PadAction.MEDIA_NEXT -> p("下一首", "Next track", "下一首")
        PadAction.MEDIA_PREV -> p("上一首", "Previous track", "上一首")
        PadAction.AUTO_ROTATE -> p("自動旋轉切換", "Auto-rotate toggle", "自动旋转切换")
        PadAction.AUTO_BRIGHTNESS -> p("自動亮度切換", "Auto-brightness toggle", "自动亮度切换")
        PadAction.VOL_UP -> p("音量+", "Volume +", "音量+")
        PadAction.VOL_DOWN -> p("音量-", "Volume -", "音量-")
        PadAction.MUTE_TOGGLE -> p("靜音切換", "Mute toggle", "静音切换")
        PadAction.BRIGHT_UP -> p("亮度+", "Brightness +", "亮度+")
        PadAction.BRIGHT_DOWN -> p("亮度-", "Brightness -", "亮度-")
        PadAction.SCREEN_AWAKE -> p("螢幕長亮", "Keep screen on", "屏幕常亮")
        PadAction.BT_PANEL -> p("藍牙面板", "Bluetooth", "蓝牙")
        PadAction.WIFI_PANEL -> p("Wi-Fi 面板", "Wi-Fi", "Wi-Fi")
        PadAction.SPLIT_SCREEN -> p("分割畫面", "Split screen", "分屏")
        PadAction.POWER_DIALOG -> p("電源選單", "Power menu", "电源菜单")
        PadAction.OPEN_SETTINGS -> p("系統設定", "System settings", "系统设置")
        PadAction.OPEN_APP_SETTINGS -> p("HeliTouch 設定", "HeliTouch settings", "HeliTouch 设置")
        PadAction.HIDE_PAD -> p("收起懸浮鈕", "Collapse pad", "收起悬浮钮")
    }
}

fun Trigger.label(ctx: Context): String {
    val lang = Prefs.language(ctx)
    fun p(tw: String, en: String, cn: String) = when (lang) {
        "en" -> en; "zh-CN" -> cn; else -> tw
    }
    return when (this) {
        Trigger.CENTER -> p("點擊（中心）", "Tap (center)", "点击（中心）")
        Trigger.UP -> p("向上滑", "Swipe up", "向上滑")
        Trigger.DOWN -> p("向下滑", "Swipe down", "向下滑")
        Trigger.LEFT -> p("向左滑", "Swipe left", "向左滑")
        Trigger.RIGHT -> p("向右滑", "Swipe right", "向右滑")
        Trigger.LONG_PRESS -> p("長按", "Long press", "长按")
        Trigger.DOUBLE_TAP -> p("雙擊", "Double tap", "双击")
    }
}
