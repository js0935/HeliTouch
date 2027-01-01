package com.helitouch.pad

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.hypot

class PadView(
    ctx: Context,
    private val onAction: (Direction) -> Unit,
    private val onCollapse: () -> Unit,
    private val onExpand: () -> Unit,
    private val onOpenConfig: () -> Unit
) : View(ctx) {

    /** 收起狀態：畫成一個小點，點一下還原 */
    var collapsed = false
        set(v) {
            field = v
            invalidate()
        }

    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop * 2.5f
    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var longFired = false

    private val longPress = Runnable {
        longFired = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onOpenConfig()
    }

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CC202124") }
    private val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    init {
        isClickable = true
        isHapticFeedbackEnabled = true
    }

    override fun onDraw(c: Canvas) {
        val r = minOf(width, height) / 2f - 2f
        val cx = width / 2f
        val cy = height / 2f

        if (collapsed) {
            bg.alpha = 140
            c.drawCircle(cx, cy, r, bg)
            fg.alpha = 200
            c.drawCircle(cx, cy, r * 0.30f, fg)
            bg.alpha = 255
            fg.alpha = 255
            return
        }

        c.drawCircle(cx, cy, r, bg)
        c.drawCircle(cx, cy, r * 0.16f, fg) // 中心點

        val a = r * 0.26f
        val o = r * 0.62f
        fun tri(px: Float, py: Float, dx: Float, dy: Float) {
            val p = Path()
            p.moveTo(px + dx * a, py + dy * a)
            p.lineTo(px - dy * a * 0.9f - dx * a * 0.5f, py + dx * a * 0.9f - dy * a * 0.5f)
            p.lineTo(px + dy * a * 0.9f - dx * a * 0.5f, py - dx * a * 0.9f - dy * a * 0.5f)
            p.close()
            c.drawPath(p, fg)
        }
        tri(cx, cy - o, 0f, -1f) // 上＝收起
        tri(cx, cy + o, 0f, 1f)  // 下＝系統控制
        tri(cx - o, cy, -1f, 0f) // 左＝首頁
        tri(cx + o, cy, 1f, 0f)  // 右＝選擇鍵
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (collapsed) {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    handler.postDelayed(longPress, 550L)
                    alpha = 0.5f
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(longPress)
                    alpha = 1f
                    if (!longFired) {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onExpand()
                    }
                    longFired = false
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPress)
                    alpha = 1f
                }
            }
            return true
        }

        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX
                downY = e.rawY
                longFired = false
                handler.postDelayed(longPress, 550L)
                alpha = 0.55f
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (hypot(e.rawX - downX, e.rawY - downY) > slop) {
                    handler.removeCallbacks(longPress)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPress)
                alpha = 1f
                if (longFired) {
                    longFired = false
                    return true
                }
                val dx = e.rawX - downX
                val dy = e.rawY - downY
                val d = when {
                    hypot(dx, dy) < slop -> Direction.CENTER
                    abs(dx) > abs(dy) -> if (dx > 0) Direction.RIGHT else Direction.LEFT
                    else -> if (dy > 0) Direction.DOWN else Direction.UP
                }
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onAction(d)
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPress)
                alpha = 1f
            }
        }
        return super.onTouchEvent(e)
    }
}
