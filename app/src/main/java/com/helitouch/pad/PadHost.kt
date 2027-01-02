// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import kotlin.math.hypot

/** 目前由誰掛著懸浮球（QuickAccessService 或 OverlayService），全 App 只有一個 */
object PadHostHolder {
    @Volatile
    var current: PadHost? = null
}

/**
 * 懸浮球的視窗宿主：加視窗／拖曳（吸附）／收起／長亮／外觀／快捷面板／徑向選單／
 * 直橫向位置記憶／鍵盤讓位／鎖屏與 App 自動隱藏，全部收在這裡。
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
    private var attached = false
    private var collapsed = false
    private var keepOn = false

    private var panel: QuickPanelView? = null
    private var radial: RadialMenuView? = null
    private var radialForwarding = false
    private val handler = Handler(Looper.getMainLooper())
    private val hidePanelRunnable = Runnable { hideQuickPanel() }

    /** 目前前景 App（由無障礙服務更新，用於 App 情境規則與自動隱藏） */
    var foregroundPackage: String? = null
        private set

    private var screenW = 0
    private var screenH = 0
    private var insetL = 0
    private var insetT = 0
    private var insetR = 0
    private var insetB = 0
    private var landscape = false
    private var metricsFromWm = false

    private var lockHidden = false
    private var appHidden = false
    private var occluded = false

    private var imeVisible = false
    private var imeTop = 0
    private var imeBaseY: Int? = null

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            Prefs.KEY_SIZE -> applySize()
            Prefs.KEY_ALPHA -> applyAlpha()
            Prefs.KEY_COLOR -> applyColor()
        }
    }

    /* ---------- 螢幕尺寸與安全區 ---------- */

    private fun dimen(name: String): Int {
        val id = ctx.resources.getIdentifier(name, "dimen", "android")
        return if (id > 0) ctx.resources.getDimensionPixelSize(id) else 0
    }

    private fun refreshMetrics() {
        var w = 0; var h = 0
        var l = 0; var t = 0; var r = 0; var b = 0
        var ok = false
        if (Build.VERSION.SDK_INT >= 30) {
            runCatching {
                val m = wm.currentWindowMetrics
                val bo = m.bounds
                w = bo.width(); h = bo.height()
                val i = m.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                l = i.left; t = i.top; r = i.right; b = i.bottom
                ok = w > 0 && h > 0
            }.onFailure { Log.w(tag, "currentWindowMetrics failed", it) }
        }
        if (!ok) {
            val p = Point()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealSize(p)
            w = p.x; h = p.y
            t = dimen("status_bar_height")
            b = dimen("navigation_bar_height")
        }
        metricsFromWm = ok
        screenW = w
        screenH = h
        if (ok) {
            insetL = l; insetT = t; insetR = r; insetB = b
        } else if (insetT == 0) {
            insetT = dimen("status_bar_height")
        }
        landscape = w > h
        Log.d(tag, "metrics ${w}x${h} insets=$insetL,$insetT,$insetR,$insetB land=$landscape wm=$ok")
    }

    private fun onInsets(insets: WindowInsets) {
        if (metricsFromWm) return
        val l: Int; val t: Int; val r: Int; val b: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val i = insets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            l = i.left; t = i.top; r = i.right; b = i.bottom
        } else {
            @Suppress("DEPRECATION")
            l = insets.systemWindowInsetLeft
            @Suppress("DEPRECATION")
            t = insets.systemWindowInsetTop
            @Suppress("DEPRECATION")
            r = insets.systemWindowInsetRight
            @Suppress("DEPRECATION")
            b = insets.systemWindowInsetBottom
        }
        if (l == insetL && t == insetT && r == insetR && b == insetB) return
        insetL = l; insetT = t; insetR = r; insetB = b
        Log.d(tag, "insets from view: $insetL,$insetT,$insetR,$insetB")
        if (attached) handler.post {
            if (attached && !occluded) {
                clampToScreen()
                wm.updateViewLayout(pad, lp)
            }
        }
    }

    private fun maxX(w: Int) = (screenW - insetR - w).coerceAtLeast(insetL)
    private fun maxY(h: Int) = (screenH - insetB - h).coerceAtLeast(insetT)

    private fun clampToScreen() {
        lp.x = lp.x.coerceIn(insetL, maxX(lp.width))
        lp.y = lp.y.coerceIn(insetT, maxY(lp.height))
    }

    private fun persistPosition() {
        Prefs.savePosition(ctx, landscape, lp.x, lp.y)
    }

    /* ---------- 掛上／移除 ---------- */

    fun attach(): Boolean {
        if (attached) return true
        refreshMetrics()
        val size = dp(Prefs.sizeDp(ctx))
        lp = WindowManager.LayoutParams(
            size, size,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val pos = Prefs.position(ctx, landscape)
            x = pos?.first ?: dp(8)
            y = pos?.second ?: dp(300)
            alpha = Prefs.alpha(ctx)
        }
        clampToScreen()

        pad = PadView(
            ctx = ctx,
            onTrigger = { trig ->
                val a = Prefs.action(ctx, trig, foregroundPackage)
                Log.d(tag, "trigger=$trig action=$a pkg=$foregroundPackage")
                ActionExecutor.perform(ctx, a)
            },
            onLongPress = { _, _ -> handleLongPress() },
            onForwardMove = { x, y -> radial?.updatePointer(x, y) },
            onForwardUp = { x, y -> radial?.finishPointer(x, y, true) },
            onForwardCancel = { radial?.finishPointer(0f, 0f, false) },
            onExpand = { expand() },
            hasDoubleTap = { Prefs.action(ctx, Trigger.DOUBLE_TAP, foregroundPackage) != PadAction.NONE }
        )
        pad.setPadColor(Prefs.color(ctx))
        pad.setOnApplyWindowInsetsListener { _, insets -> onInsets(insets); insets }

        return try {
            wm.addView(pad, lp)
            attached = true
            prefs.registerOnSharedPreferenceChangeListener(prefListener)
            attachDrag()
            Log.d(tag, "pad added type=$windowType at ${lp.x},${lp.y} size=${lp.width}")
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
        hideRadialMenu()
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        handler.removeCallbacksAndMessages(null)
        try {
            wm.removeView(pad)
        } catch (e: Throwable) {
            Log.w(tag, "removeView", e)
        }
        occluded = false
        collapsed = false
    }

    /* ---------- 拖曳＋靠邊吸附 ---------- */

    private fun attachDrag() {
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var dragging = false
        var downTime = 0L
        var anim: ValueAnimator? = null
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
                    Log.d(tag, "touchDown lp=$startX,$startY raw=${e.rawX},${e.rawY}")
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (pad.forwardingRadial) return@setOnTouchListener false
                    val dx = e.rawX - touchX
                    val dy = e.rawY - touchY
                    if (!dragging && hypot(dx, dy) > dragSlop &&
                        SystemClock.uptimeMillis() - downTime > 300
                    ) {
                        dragging = true
                        anim?.cancel()
                        pad.resetTouchState()
                        imeBaseY = null
                        hideQuickPanel()
                        Log.d(tag, "dragStart lp=$startX,$startY raw=${e.rawX},${e.rawY} t=${SystemClock.uptimeMillis() - downTime}")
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
                        dragging = false
                        anim = null
                        Log.d(tag, "dragEnd lp=${lp.x},${lp.y} raw=${e.rawX},${e.rawY} action=${e.actionMasked}")
                        if (e.actionMasked == MotionEvent.ACTION_CANCEL) {
                            clampToScreen()
                            wm.updateViewLayout(pad, lp)
                            persistPosition()
                        } else {
                            finishDrag()
                        }
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    private fun finishDrag() {
        clampToScreen()
        if (!Prefs.snapEdge(ctx)) {
            wm.updateViewLayout(pad, lp)
            persistPosition()
            return
        }
        val mid = (insetL + screenW - insetR) / 2
        val target = if (lp.x + lp.width / 2 < mid) insetL else maxX(lp.width)
        animateSnapX(target)
    }

    private fun animateSnapX(to: Int) {
        val from = lp.x
        if (from == to) {
            wm.updateViewLayout(pad, lp)
            persistPosition()
            return
        }
        val anim = ValueAnimator.ofInt(from, to).setDuration(160L)
        anim.interpolator = DecelerateInterpolator()
        anim.addUpdateListener {
            lp.x = it.animatedValue as Int
            wm.updateViewLayout(pad, lp)
        }
        anim.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                clampToScreen()
                wm.updateViewLayout(pad, lp)
                persistPosition()
                Log.d(tag, "snapped to ${lp.x},${lp.y}")
            }
        })
        anim.start()
    }

    /* ---------- 收起 / 還原 ---------- */

    fun collapse() {
        if (collapsed || !attached) return
        hideQuickPanel()
        hideRadialMenu()
        collapsed = true
        pad.collapsed = true
        lp.width = dp(30)
        lp.height = dp(30)
        lp.alpha = 0.75f
        clampToScreen()
        snapToEdge()
        wm.updateViewLayout(pad, lp)
        toast(tr(ctx, "已收起，點小點還原", "Collapsed — tap the dot to restore", "已收起，点小点还原"))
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
        persistPosition()
    }

    private fun snapToEdge() {
        lp.x = if (lp.x + lp.width / 2 < screenW / 2) insetL + dp(2) else maxX(lp.width) - dp(2)
        clampToScreen()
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

    /** 匯入備份後重新載入所有即時狀態 */
    fun reloadFromPrefs() {
        if (!attached) return
        hideQuickPanel()
        hideRadialMenu()
        refreshMetrics()
        imeBaseY = null
        if (collapsed) {
            lp.width = dp(30); lp.height = dp(30); lp.alpha = 0.75f
        } else {
            val s = dp(Prefs.sizeDp(ctx))
            lp.width = s; lp.height = s
            lp.alpha = Prefs.alpha(ctx)
        }
        val pos = Prefs.position(ctx, landscape)
        lp.x = pos?.first ?: dp(8)
        lp.y = pos?.second ?: dp(300)
        clampToScreen()
        pad.setPadColor(Prefs.color(ctx))
        applyOcclusion()
        wm.updateViewLayout(pad, lp)
        persistPosition()
        Log.d(tag, "reloaded from prefs")
    }

    fun resetPosition() {
        if (!attached) return
        refreshMetrics()
        Prefs.resetPosition(ctx)
        lp.x = dp(8)
        lp.y = dp(300)
        clampToScreen()
        wm.updateViewLayout(pad, lp)
        persistPosition()
        toast(tr(ctx, "位置已重置", "Position reset", "位置已重置"))
    }

    /* ---------- 螢幕長亮：把 FLAG_KEEP_SCREEN_ON 掛在懸浮視窗上 ---------- */

    fun toggleKeepScreenOn() {
        if (!attached) return
        keepOn = !keepOn
        lp.flags = if (keepOn) {
            lp.flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        } else {
            lp.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON.inv()
        }
        wm.updateViewLayout(pad, lp)
        toast(if (keepOn) tr(ctx, "螢幕長亮：開", "Keep screen on: ON", "屏幕常亮：开")
        else tr(ctx, "螢幕長亮：關", "Keep screen on: OFF", "屏幕常亮：关"))
    }

    /* ---------- 螢幕方向：直向／橫向分開記憶位置 ---------- */

    fun onConfigurationChanged() {
        if (!attached) return
        val oldLand = landscape
        Prefs.savePosition(ctx, oldLand, lp.x, lp.y)
        refreshMetrics()
        imeBaseY = null
        val pos = Prefs.position(ctx, landscape)
        lp.x = pos?.first ?: dp(8)
        lp.y = pos?.second ?: dp(300)
        clampToScreen()
        hideQuickPanel()
        hideRadialMenu()
        wm.updateViewLayout(pad, lp)
        Log.d(tag, "configChanged -> land=$landscape pos=${lp.x},${lp.y}")
    }

    /* ---------- 自動隱藏：指定 App／鎖屏 ---------- */

    fun onForegroundPackage(pkg: String?) {
        if (pkg == null) return
        val changed = pkg != foregroundPackage
        foregroundPackage = pkg
        val hidden = Prefs.hiddenApps(ctx).contains(pkg)
        if (hidden != appHidden) {
            appHidden = hidden
            applyOcclusion()
            Log.d(tag, "appHidden=$hidden pkg=$pkg")
        } else if (changed) {
            Log.d(tag, "foreground pkg=$pkg")
        }
    }

    fun setLockedHidden(hidden: Boolean) {
        if (lockHidden == hidden) return
        lockHidden = hidden
        applyOcclusion()
        Log.d(tag, "lockHidden=$hidden")
    }

    private fun applyOcclusion() {
        if (!attached) return
        val hide = lockHidden || appHidden
        if (hide == occluded) return
        occluded = hide
        if (hide) {
            hideQuickPanel()
            hideRadialMenu()
            pad.visibility = View.INVISIBLE
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            pad.visibility = View.VISIBLE
            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            clampToScreen()
        }
        wm.updateViewLayout(pad, lp)
        // 恢復顯示時重算鍵盤讓位（避免隱藏期間鍵盤開關造成位置卡住）
        if (!hide) handler.post { applyImeAvoidance() }
    }

    /* ---------- 鍵盤彈出時上移讓位 ---------- */

    fun onImeChanged(visible: Boolean, top: Int) {
        imeVisible = visible
        imeTop = top
        Log.d(tag, "ime visible=$visible top=$top")
        handler.post { applyImeAvoidance() }
    }

    private fun applyImeAvoidance() {
        if (!attached) return
        if (imeBaseY != null && (!imeVisible || !Prefs.keyboardAvoid(ctx))) {
            val base = imeBaseY ?: return
            imeBaseY = null
            lp.y = base.coerceIn(insetT, maxY(lp.height))
            wm.updateViewLayout(pad, lp)
            return
        }
        if (occluded || collapsed) return
        if (imeVisible && Prefs.keyboardAvoid(ctx)) {
            val limit = (imeTop - dp(8) - lp.height).coerceAtLeast(insetT)
            if (lp.y > limit) {
                if (imeBaseY == null) imeBaseY = lp.y
                lp.y = limit
                wm.updateViewLayout(pad, lp)
                Log.d(tag, "ime shifted pad up to y=${lp.y}")
            }
        }
    }

    /* ---------- 長按與動作派發 ---------- */

    private fun handleLongPress(): Boolean {
        val a = Prefs.action(ctx, Trigger.LONG_PRESS, foregroundPackage)
        Log.d(tag, "longPress action=$a pkg=$foregroundPackage")
        if (a == PadAction.RADIAL_MENU) {
            return openRadial(forwarding = true)
        }
        ActionExecutor.perform(ctx, a)
        return false
    }

    /* ---------- 下滑快捷面板 ---------- */

    fun showQuickPanel() {
        if (!attached || occluded) return
        if (panel != null) {
            hideQuickPanel()
            return
        }
        hideRadialMenu()
        val actions = Prefs.panelItems(ctx)
        if (actions.isEmpty()) {
            toast(tr(ctx, "快捷面板沒有按鈕，請到設定加入", "Quick panel has no buttons — add some in settings", "快捷面板没有按钮，请到设置添加"))
            return
        }
        val v = QuickPanelView(
            ctx = ctx,
            actions = actions,
            tint = Prefs.color(ctx),
            onPick = { a ->
                hideQuickPanel()
                pad.feedbackAction()
                performAction(a)
            },
            onHint = { a -> toast(a.label(ctx)) },
            onDismiss = { hideQuickPanel() }
        )
        val top = Prefs.panelPosition(ctx) == "top"
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (top) Gravity.TOP else Gravity.BOTTOM) or Gravity.CENTER_HORIZONTAL
            y = (if (top) insetT else insetB) + dp(64)
        }
        try {
            wm.addView(v, p)
            panel = v
            handler.postDelayed(hidePanelRunnable, Prefs.panelTimeout(ctx) * 1000L)
            Log.d(tag, "quick panel shown items=${actions.size} top=$top")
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

    /* ---------- 徑向選單 ---------- */

    /** 由動作或雙擊等觸發：全螢幕可觸控模式 */
    fun showRadialMenu() {
        if (!attached || occluded) return
        if (radial != null) {
            hideRadialMenu()
            return
        }
        openRadial(forwarding = false)
    }

    private fun openRadial(forwarding: Boolean): Boolean {
        if (!attached || occluded) return false
        val actions = Prefs.radialItems(ctx)
        if (actions.isEmpty()) {
            toast(tr(ctx, "徑向選單沒有項目，請到設定加入", "Radial menu is empty — add items in settings", "径向菜单没有项目，请到设置添加"))
            return false
        }
        hideQuickPanel()
        hideRadialMenu()
        val cx = lp.x + lp.width / 2f
        val cy = lp.y + lp.height / 2f
        val v = RadialMenuView(
            ctx = ctx,
            actions = actions,
            anchorX = cx,
            anchorY = cy,
            safeL = insetL,
            safeT = insetT,
            safeR = screenW - insetR,
            safeB = screenH - insetB,
            tint = Prefs.color(ctx),
            requireDrag = forwarding,
            onPick = { a ->
                hideRadialMenu()
                pad.feedbackAction()
                performAction(a)
            },
            onCancel = { hideRadialMenu() },
            onTick = { pad.feedbackAction() }
        )
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            (if (forwarding) WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0)
        val p = WindowManager.LayoutParams(screenW, screenH, windowType, flags, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }
        return try {
            wm.addView(v, p)
            radial = v
            radialForwarding = forwarding
            Log.d(tag, "radial menu shown forwarding=$forwarding items=${actions.size}")
            true
        } catch (e: Throwable) {
            Log.e(tag, "radial addView failed", e)
            false
        }
    }

    fun hideRadialMenu() {
        radialForwarding = false
        val v = radial ?: return
        radial = null
        try {
            wm.removeView(v)
        } catch (e: Throwable) {
            Log.w(tag, "radial removeView", e)
        }
    }

    /* ---------- 截圖時隱藏所有懸浮介面 ---------- */

    /** 截圖前呼叫：收起快捷面板與徑向選單，並暫時隱藏懸浮球；回傳原本是否可見（供還原） */
    fun hideForScreenshot(): Boolean {
        if (!attached) return false
        hideQuickPanel()
        hideRadialMenu()
        val wasVisible = !occluded && pad.visibility == View.VISIBLE
        if (wasVisible) {
            pad.visibility = View.INVISIBLE
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            wm.updateViewLayout(pad, lp)
        }
        Log.d(tag, "hideForScreenshot wasVisible=$wasVisible")
        return wasVisible
    }

    /** 截圖完成（成功或失敗）後呼叫：還原懸浮球顯示 */
    fun restoreAfterScreenshot(wasVisible: Boolean) {
        if (!attached || !wasVisible || occluded) return
        pad.visibility = View.VISIBLE
        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        clampToScreen()
        wm.updateViewLayout(pad, lp)
        Log.d(tag, "restoreAfterScreenshot")
    }

    private fun performAction(a: PadAction) {
        Log.d(tag, "panel/radial action=$a pkg=$foregroundPackage")
        ActionExecutor.perform(ctx, a)
    }

    fun toast(msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }
}
