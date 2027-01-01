package com.helitouch.pad

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Toast
import kotlin.math.hypot

/** 目前由誰掛著懸浮球（QuickAccessService 或 OverlayService），全 App 只有一個 */
object PadHostHolder {
    @Volatile
    var current: PadHost? = null
}

/**
 * 懸浮球的視窗宿主。把「加視窗 / 拖曳 / 收起 / 長亮 / 大小 / 透明度」全部收在這裡，
 * 呼叫端只決定用哪個 WindowManager 與哪個 window type：
 *  - QuickAccessService → TYPE_ACCESSIBILITY_OVERLAY（免 SYSTEM_ALERT_WINDOW）
 *  - OverlayService     → TYPE_APPLICATION_OVERLAY（需懸浮窗權限）
 */
class PadHost(
    private val ctx: Context,
    private val wm: WindowManager,
    val windowType: Int
) {
    private val tag = "HeliTouch"
    private val prefs = Prefs.get(ctx)
    private val d = ctx.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()

    private lateinit var pad: PadView
    private lateinit var lp: WindowManager.LayoutParams
    private var keepOn = false
    private var collapsed = false
    private var attached = false

    private var panel: QuickPanelView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val hidePanelRunnable = Runnable { hideQuickPanel() }

    /** 下滑彈出的一整排快捷按鈕 */
    private val panelItems = listOf(
        QuickPanelView.Item(QuickPanelView.Icon.WIFI, PadAction.WIFI_PANEL),
        QuickPanelView.Item(QuickPanelView.Icon.BLUETOOTH, PadAction.BT_PANEL),
        QuickPanelView.Item(QuickPanelView.Icon.MUTE, PadAction.MUTE_TOGGLE),
        QuickPanelView.Item(QuickPanelView.Icon.VOLUME_UP, PadAction.VOL_UP),
        QuickPanelView.Item(QuickPanelView.Icon.KEEP_ON, PadAction.SCREEN_AWAKE),
        QuickPanelView.Item(QuickPanelView.Icon.SCREENSHOT, PadAction.SCREENSHOT),
        QuickPanelView.Item(QuickPanelView.Icon.SETTINGS, PadAction.OPEN_SETTINGS)
    )

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            Prefs.KEY_SIZE -> applySize()
            Prefs.KEY_ALPHA -> applyAlpha()
            Prefs.KEY_COLOR -> applyColor()
        }
    }

    fun attach(): Boolean {
        if (attached) return true

        val size = dp(Prefs.sizeDp(ctx))
        lp = WindowManager.LayoutParams(
            size, size,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt("x", dp(8))
            y = prefs.getInt("y", dp(300))
            alpha = Prefs.alpha(ctx)
        }

        pad = PadView(
            ctx = ctx,
            onAction = { dir ->
                val a = Prefs.action(ctx, dir)
                Log.d(tag, "gesture=$dir action=$a")
                ActionExecutor.perform(ctx, a)
            },
            onCollapse = { collapse() },
            onExpand = { expand() },
            onOpenConfig = { openConfig() }
        )
        pad.setPadColor(Prefs.color(ctx))

        return try {
            wm.addView(pad, lp)
            attached = true
            prefs.registerOnSharedPreferenceChangeListener(prefListener)
            Log.d(tag, "pad added type=$windowType")
            attachDrag()
            true
        } catch (e: Throwable) {
            Log.e(tag, "addView failed type=$windowType", e)
            false
        }
    }

    fun detach() {
        if (!attached) return
        attached = false
        hideQuickPanel()
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        try {
            wm.removeView(pad)
        } catch (e: Throwable) {
            Log.w(tag, "removeView", e)
        }
    }

    /* ---------- 拖曳 ---------- */

    private fun attachDrag() {
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var dragging = false
        var downTime = 0L
        val dragSlop = dp(10).toFloat()

        pad.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    touchX = e.rawX
                    touchY = e.rawY
                    downTime = SystemClock.uptimeMillis()
                    dragging = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - touchX
                    val dy = e.rawY - touchY
                    if (!dragging && hypot(dx, dy) > dragSlop &&
                        SystemClock.uptimeMillis() - downTime > 300
                    ) {
                        dragging = true
                    }
                    if (dragging) {
                        lp.x = (startX + dx).toInt()
                        lp.y = (startY + dy).toInt()
                        wm.updateViewLayout(pad, lp)
                        true
                    } else {
                        false
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        prefs.edit().putInt("x", lp.x).putInt("y", lp.y).apply()
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    /* ---------- 收起 / 還原 ---------- */

    fun collapse() {
        if (collapsed) return
        hideQuickPanel()
        collapsed = true
        pad.collapsed = true
        lp.width = dp(30)
        lp.height = dp(30)
        lp.alpha = 0.75f
        snapToEdge()
        wm.updateViewLayout(pad, lp)
        toast("已收起，點小點還原")
    }

    fun expand() {
        if (!collapsed) return
        collapsed = false
        pad.collapsed = false
        val s = dp(Prefs.sizeDp(ctx))
        lp.width = s
        lp.height = s
        lp.alpha = Prefs.alpha(ctx)
        clampToScreen()
        wm.updateViewLayout(pad, lp)
    }

    private fun snapToEdge() {
        val sw = ctx.resources.displayMetrics.widthPixels
        lp.x = if (lp.x + lp.width / 2 < sw / 2) dp(2) else sw - lp.width - dp(2)
    }

    private fun clampToScreen() {
        val sw = ctx.resources.displayMetrics.widthPixels
        val sh = ctx.resources.displayMetrics.heightPixels
        lp.x = lp.x.coerceIn(0, (sw - lp.width).coerceAtLeast(0))
        lp.y = lp.y.coerceIn(0, (sh - lp.height).coerceAtLeast(0))
    }

    /* ---------- 設定即時套用 ---------- */

    private fun applySize() {
        if (!attached || collapsed) return
        val s = dp(Prefs.sizeDp(ctx))
        lp.width = s
        lp.height = s
        clampToScreen()
        wm.updateViewLayout(pad, lp)
    }

    private fun applyAlpha() {
        if (!attached || collapsed) return
        lp.alpha = Prefs.alpha(ctx)
        wm.updateViewLayout(pad, lp)
    }

    private fun applyColor() {
        if (!attached) return
        pad.setPadColor(Prefs.color(ctx))
    }

    fun resetPosition() {
        if (!attached) return
        lp.x = dp(8)
        lp.y = dp(300)
        clampToScreen()
        wm.updateViewLayout(pad, lp)
        prefs.edit().putInt("x", lp.x).putInt("y", lp.y).apply()
        toast("位置已重置")
    }

    /* ---------- 螢幕長亮：把 FLAG_KEEP_SCREEN_ON 掛在懸浮視窗上 ---------- */

    fun toggleKeepScreenOn() {
        keepOn = !keepOn
        lp.flags = if (keepOn) {
            lp.flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        } else {
            lp.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON.inv()
        }
        wm.updateViewLayout(pad, lp)
        toast(if (keepOn) "螢幕長亮：開" else "螢幕長亮：關")
    }

    /* ---------- 下滑快捷面板 ---------- */

    fun showQuickPanel() {
        if (panel != null) {
            hideQuickPanel()
            return
        }
        if (!attached) return

        val v = QuickPanelView(
            ctx = ctx,
            items = panelItems,
            tint = Prefs.color(ctx),
            onPick = { item ->
                hideQuickPanel()
                ActionExecutor.perform(ctx, item.action)
            },
            onDismiss = { hideQuickPanel() }
        )
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(96)
        }
        try {
            wm.addView(v, lp)
            panel = v
            handler.postDelayed(hidePanelRunnable, 6000)
            Log.d(tag, "quick panel shown")
        } catch (e: Throwable) {
            Log.e(tag, "panel addView failed", e)
        }
    }

    fun hideQuickPanel() {
        handler.removeCallbacks(hidePanelRunnable)
        val v = panel ?: return
        panel = null
        try {
            wm.removeView(v)
        } catch (e: Throwable) {
            Log.w(tag, "panel removeView", e)
        }
    }

    fun toast(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    private fun openConfig() {
        ctx.startActivity(
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
