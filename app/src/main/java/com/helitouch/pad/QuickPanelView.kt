// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View

/** 下滑彈出的一整排快捷按鈕（純圖示）；底色與圖示對比色跟著懸浮圓圈顏色走 */
class QuickPanelView(
    ctx: Context,
    private val actions: List<PadAction>,
    tint: Int,
    private val onPick: (PadAction) -> Unit,
    private val onHint: (PadAction) -> Unit,
    private val onDismiss: () -> Unit
) : View(ctx) {

    private val density = resources.displayMetrics.density
    private val screenW = resources.displayMetrics.widthPixels

    /** 每格寬度：最多 56dp，窄螢幕或項目多時自動縮小塞滿一排（左右各留 12dp） */
    private val cellW: Int = minOf(
        (56 * density).toInt(),
        (screenW - (24 * density).toInt()) / actions.size.coerceAtLeast(1)
    )
    private val cellH: Int = (56 * density).toInt()

    private val iconColor: Int =
        if (luminance(tint) > 0.6f) 0xFF202124.toInt() else Color.WHITE

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (tint and 0x00FFFFFF) or (0xE6 shl 24)
    }
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (iconColor and 0x00FFFFFF) or (0x33 shl 24)
    }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = iconColor
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = iconColor
        style = Paint.Style.FILL
    }
    private val rect = RectF()

    private val handler = Handler(Looper.getMainLooper())
    private var pressed = -1
    private var hintFired = false
    private val hintRunnable = Runnable {
        val i = pressed
        if (i in actions.indices) {
            hintFired = true
            pressed = -1
            invalidate()
            performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            onHint(actions[i])
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(cellW * actions.size, cellH)
    }

    override fun onDraw(c: Canvas) {
        val r = 16 * density
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        c.drawRoundRect(rect, r, r, bg)

        val s = minOf(20 * density, cellW * 0.45f)
        actions.forEachIndexed { i, a ->
            val cx = i * cellW + cellW / 2f
            if (i == pressed) c.drawCircle(cx, height / 2f, cellW * 0.38f, highlight)
            ActionIcons.draw(c, a, cx, height / 2f, s, stroke, fill)
        }
    }

    private fun indexAt(x: Float): Int = (x / cellW).toInt()

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_OUTSIDE -> {
                cleanup()
                onDismiss()
                return true
            }
            MotionEvent.ACTION_DOWN -> {
                hintFired = false
                pressed = indexAt(e.x).takeIf { it in actions.indices } ?: -1
                invalidate()
                handler.postDelayed(hintRunnable, 420L)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val i = indexAt(e.x).takeIf { it in actions.indices } ?: -1
                if (i != pressed && !hintFired) {
                    pressed = i
                    invalidate()
                    handler.removeCallbacks(hintRunnable)
                    if (i >= 0) handler.postDelayed(hintRunnable, 420L)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(hintRunnable)
                val i = indexAt(e.x)
                val fired = hintFired
                cleanup()
                if (!fired && i in actions.indices) onPick(actions[i]) else if (!fired) onDismiss()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                cleanup()
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    private fun cleanup() {
        handler.removeCallbacks(hintRunnable)
        hintFired = false
        pressed = -1
        invalidate()
    }
}

/** 相對亮度 0..1，用來決定圖示要配白字還是深色字 */
internal fun luminance(argb: Int): Float {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    return 0.299f * r + 0.587f * g + 0.114f * b
}
