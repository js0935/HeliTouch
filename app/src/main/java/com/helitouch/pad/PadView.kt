// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.hypot

class PadView(
    ctx: Context,
    private val onTrigger: (Trigger) -> Unit,
    /** 長按：回傳 true 表示已接手逕向選單的座標轉發（手指還沒放開） */
    private val onLongPress: (Float, Float) -> Boolean,
    private val onForwardMove: (Float, Float) -> Unit,
    private val onForwardUp: (Float, Float) -> Unit,
    private val onForwardCancel: () -> Unit,
    private val onExpand: () -> Unit,
    private val hasDoubleTap: () -> Boolean
) : View(ctx) {

    /** 收起狀態：畫成一個小點，點一下還原 */
    var collapsed = false
        set(v) {
            field = v
            invalidate()
        }

    /** 是否正在把觸控座標轉發給長按展開的徑向選單（此時 PadHost 不可啟動拖曳） */
    val forwardingRadial: Boolean get() = forwarding

    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop * 2.5f
    private val longPressMs = 500L
    private val doubleTapMs = ViewConfiguration.getDoubleTapTimeout().toLong()
    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var longFired = false
    private var forwarding = false
    private var secondTap = false
    private var pendingCenter: Runnable? = null

    private val longPress = Runnable {
        longFired = true
        feedbackLong()
        if (onLongPress(lastX, lastY)) forwarding = true
    }
    private val collapsedRunnable = Runnable {
        longFired = true
        feedbackLong()
        if (onLongPress(lastX, lastY)) forwarding = true
    }

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Prefs.DEFAULT_COLOR }

    init {
        isClickable = true
        isHapticFeedbackEnabled = true
    }

    /** 設定圓圈顏色（ARGB，不透明）；由 PadHost 監聽設定變更即時呼叫 */
    fun setPadColor(argb: Int) {
        bg.color = argb or 0xFF000000.toInt()
        invalidate()
    }

    /* ---------- 觸覺回饋（依設定：關／標準／強） ---------- */

    private fun vibrate(constant: Int, strong: Boolean = false) {
        val mode = Prefs.haptics(context)
        if (mode == 0) return
        val c = if (mode == 2 || strong) HapticFeedbackConstants.LONG_PRESS else constant
        performHapticFeedback(c)
    }

    private fun feedbackLong() = vibrate(HapticFeedbackConstants.LONG_PRESS, strong = false)
    private fun feedbackTick() = vibrate(HapticFeedbackConstants.CLOCK_TICK, strong = false)

    fun feedbackAction() = vibrate(HapticFeedbackConstants.VIRTUAL_KEY, strong = false)

    override fun onDraw(c: Canvas) {
        val r = minOf(width, height) / 2f - 2f
        val cx = width / 2f
        val cy = height / 2f

        if (collapsed) {
            bg.alpha = 140
            c.drawCircle(cx, cy, r, bg)
            bg.alpha = 255
            return
        }
        c.drawCircle(cx, cy, r, bg)
    }

    private fun cancelPendingCenter() {
        pendingCenter?.let { handler.removeCallbacks(it) }
        pendingCenter = null
    }

    /** 拖曳開始時由 PadHost 呼叫：取消手勢狀態，避免殘留半透明或誤觸 */
    fun resetTouchState() {
        handler.removeCallbacks(longPress)
        cancelPendingCenter()
        alpha = 1f
        longFired = false
        secondTap = false
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (forwarding) {
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> onForwardMove(e.rawX, e.rawY)
                MotionEvent.ACTION_UP -> {
                    forwarding = false
                    alpha = 1f
                    onForwardUp(e.rawX, e.rawY)
                }
                MotionEvent.ACTION_CANCEL -> {
                    forwarding = false
                    alpha = 1f
                    onForwardCancel()
                }
            }
            return true
        }

        if (collapsed) return collapsedTouch(e)

        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX
                downY = e.rawY
                lastX = downX
                lastY = downY
                longFired = false
                secondTap = pendingCenter != null
                cancelPendingCenter()
                handler.postDelayed(longPress, longPressMs)
                alpha = 0.55f
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                lastX = e.rawX
                lastY = e.rawY
                if (hypot(e.rawX - downX, e.rawY - downY) > slop) {
                    handler.removeCallbacks(longPress)
                    secondTap = false
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPress)
                alpha = 1f
                if (longFired) {
                    longFired = false
                    secondTap = false
                    return true
                }
                val dx = e.rawX - downX
                val dy = e.rawY - downY
                if (hypot(dx, dy) < slop) {
                    val wasSecond = secondTap
                    secondTap = false
                    when {
                        wasSecond && hasDoubleTap() -> {
                            feedbackAction()
                            onTrigger(Trigger.DOUBLE_TAP)
                        }
                        hasDoubleTap() -> {
                            val r = Runnable {
                                pendingCenter = null
                                feedbackAction()
                                onTrigger(Trigger.CENTER)
                            }
                            pendingCenter = r
                            handler.postDelayed(r, doubleTapMs)
                        }
                        else -> {
                            feedbackAction()
                            onTrigger(Trigger.CENTER)
                        }
                    }
                } else {
                    secondTap = false
                    val d = if (abs(dx) > abs(dy)) {
                        if (dx > 0) Trigger.RIGHT else Trigger.LEFT
                    } else {
                        if (dy > 0) Trigger.DOWN else Trigger.UP
                    }
                    feedbackAction()
                    onTrigger(d)
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPress)
                alpha = 1f
                longFired = false
                secondTap = false
            }
        }
        return super.onTouchEvent(e)
    }

    private fun collapsedTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX
                downY = e.rawY
                lastX = downX
                lastY = downY
                longFired = false
                alpha = 0.5f
                handler.postDelayed(collapsedRunnable, longPressMs)
            }
            MotionEvent.ACTION_MOVE -> {
                // 快速滑動（拖曳由 PadHost 接手）不算長按
                if (hypot(e.rawX - downX, e.rawY - downY) > slop) {
                    handler.removeCallbacks(collapsedRunnable)
                }
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(collapsedRunnable)
                alpha = 1f
                if (longFired) {
                    longFired = false
                } else {
                    feedbackAction()
                    onExpand()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(collapsedRunnable)
                alpha = 1f
                longFired = false
            }
        }
        return true
    }
}
