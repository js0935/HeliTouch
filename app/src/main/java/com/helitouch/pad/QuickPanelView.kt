package com.helitouch.pad

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

/** 下滑彈出的一整排快捷按鈕 */
class QuickPanelView(
    ctx: Context,
    private val items: List<Item>,
    private val onPick: (Item) -> Unit,
    private val onDismiss: () -> Unit
) : View(ctx) {

    data class Item(val label: String, val action: PadAction)

    private val density = resources.displayMetrics.density
    private val screenW = resources.displayMetrics.widthPixels

    /** 每格寬度：最多 60dp，窄螢幕時自動縮到剛好塞滿一排 */
    private val cellW: Int = minOf((60 * density).toInt(), screenW / items.size.coerceAtLeast(1))
    private val cellH: Int = (56 * density).toInt()

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6202124") }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = 12 * density
    }
    private val rect = RectF()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(cellW * items.size, cellH)
    }

    override fun onDraw(c: Canvas) {
        val r = 16 * density
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        c.drawRoundRect(rect, r, r, bg)

        val cy = height / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        items.forEachIndexed { i, item ->
            val cx = i * cellW + cellW / 2f
            c.drawText(item.label, cx, cy, textPaint)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_OUTSIDE -> {
                onDismiss()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val i = (e.x / cellW).toInt()
                if (i in items.indices) onPick(items[i]) else onDismiss()
                return true
            }
            MotionEvent.ACTION_DOWN -> return true
        }
        return super.onTouchEvent(e)
    }
}
