package com.helitouch.pad

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

/** 下滑彈出的一整排快捷按鈕（圖示）；底色與圖示對比色跟著懸浮圓圈顏色走 */
class QuickPanelView(
    ctx: Context,
    private val items: List<Item>,
    private val tint: Int,
    private val onPick: (Item) -> Unit,
    private val onDismiss: () -> Unit
) : View(ctx) {

    enum class Icon { WIFI, BLUETOOTH, MUTE, VOLUME_UP, KEEP_ON, SCREENSHOT, SETTINGS }

    data class Item(val icon: Icon, val action: PadAction)

    private val density = resources.displayMetrics.density
    private val screenW = resources.displayMetrics.widthPixels

    /** 每格寬度：最多 56dp，窄螢幕時自動縮到剛好塞滿一排（左右各留 12dp） */
    private val cellW: Int = minOf(
        (56 * density).toInt(),
        (screenW - (24 * density).toInt()) / items.size.coerceAtLeast(1)
    )
    private val cellH: Int = (56 * density).toInt()

    // 淺色底用深色圖示、深色底用白色圖示
    private val iconColor: Int =
        if (luminance(tint) > 0.6f) 0xFF202124.toInt() else Color.WHITE

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (tint and 0x00FFFFFF) or (0xE6 shl 24)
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
    private val path = Path()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(cellW * items.size, cellH)
    }

    override fun onDraw(c: Canvas) {
        val r = 16 * density
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        c.drawRoundRect(rect, r, r, bg)

        val s = 20 * density
        items.forEachIndexed { i, item ->
            val cx = i * cellW + cellW / 2f
            val cy = height / 2f
            drawIcon(c, item.icon, cx, cy, s)
        }
    }

    private fun drawIcon(c: Canvas, icon: Icon, cx: Float, cy: Float, s: Float) {
        when (icon) {
            Icon.WIFI -> {
                val base = cy + 0.55f * s
                c.drawCircle(cx, base, 0.14f * s, fill)
                for (k in 0..2) {
                    val rr = (0.34f + k * 0.33f) * s
                    rect.set(cx - rr, base - rr, cx + rr, base + rr)
                    c.drawArc(rect, 225f, 90f, false, stroke)
                }
            }

            Icon.BLUETOOTH -> {
                path.reset()
                path.moveTo(cx - 0.55f * s, cy + 0.5f * s)
                path.lineTo(cx + 0.55f * s, cy - 0.5f * s)
                path.lineTo(cx, cy - 0.95f * s)
                path.lineTo(cx, cy + 0.95f * s)
                path.lineTo(cx + 0.55f * s, cy + 0.5f * s)
                path.lineTo(cx - 0.55f * s, cy - 0.5f * s)
                c.drawPath(path, stroke)
            }

            Icon.MUTE -> {
                speaker(c, cx, cy, s)
                c.drawLine(cx + 0.30f * s, cy - 0.30f * s, cx + 0.80f * s, cy + 0.30f * s, stroke)
                c.drawLine(cx + 0.80f * s, cy - 0.30f * s, cx + 0.30f * s, cy + 0.30f * s, stroke)
            }

            Icon.VOLUME_UP -> {
                speaker(c, cx, cy, s)
                val ax = cx - 0.02f * s
                for (k in 0..1) {
                    val rr = (0.36f + k * 0.32f) * s
                    rect.set(ax - rr, cy - rr, ax + rr, cy + rr)
                    c.drawArc(rect, -50f, 100f, false, stroke)
                }
            }

            Icon.KEEP_ON -> {
                // 眼睛：螢幕長亮
                path.reset()
                path.moveTo(cx - 0.92f * s, cy)
                path.quadTo(cx, cy - 0.92f * s, cx + 0.92f * s, cy)
                path.quadTo(cx, cy + 0.92f * s, cx - 0.92f * s, cy)
                path.close()
                c.drawPath(path, stroke)
                c.drawCircle(cx, cy, 0.30f * s, fill)
            }

            Icon.SCREENSHOT -> {
                // 四角取景框＋中心圓：截圖
                val arm = 0.32f * s
                for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
                    val x = cx + sx * 0.84f * s
                    val y = cy + sy * 0.68f * s
                    c.drawLine(x, y, x - sx * arm, y, stroke)
                    c.drawLine(x, y, x, y - sy * arm, stroke)
                }
                c.drawCircle(cx, cy, 0.26f * s, fill)
            }

            Icon.SETTINGS -> {
                // 三條滑桿：設定
                val left = cx - 0.86f * s
                val right = cx + 0.86f * s
                val gap = 0.30f * s
                val rows = floatArrayOf(cy - 0.52f * s, cy, cy + 0.52f * s)
                val knobs = floatArrayOf(cx - 0.32f * s, cx + 0.34f * s, cx - 0.04f * s)
                for (i in rows.indices) {
                    val y = rows[i]
                    val kx = knobs[i]
                    c.drawLine(left, y, kx - gap, y, stroke)
                    c.drawLine(kx + gap, y, right, y, stroke)
                    c.drawCircle(kx, y, 0.19f * s, fill)
                }
            }
        }
    }

    private fun speaker(c: Canvas, cx: Float, cy: Float, s: Float) {
        path.reset()
        path.moveTo(cx - 0.75f * s, cy - 0.22f * s)
        path.lineTo(cx - 0.42f * s, cy - 0.22f * s)
        path.lineTo(cx - 0.02f * s, cy - 0.62f * s)
        path.lineTo(cx - 0.02f * s, cy + 0.62f * s)
        path.lineTo(cx - 0.42f * s, cy + 0.22f * s)
        path.lineTo(cx - 0.75f * s, cy + 0.22f * s)
        path.close()
        c.drawPath(path, fill)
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

/** 相對亮度 0..1，用來決定圖示要配白字還是深色字 */
private fun luminance(argb: Int): Float {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    return 0.299f * r + 0.587f * g + 0.114f * b
}
