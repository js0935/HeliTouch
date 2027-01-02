// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** 所有動作的共用自繪圖示（快捷面板、徑向選單都用同一套） */
object ActionIcons {
    fun draw(c: Canvas, action: PadAction, cx: Float, cy: Float, s: Float, stroke: Paint, fill: Paint) {
        when (action) {
            PadAction.NONE -> {
                c.drawCircle(cx, cy, 0.72f * s, stroke)
                c.drawLine(cx - 0.5f * s, cy + 0.5f * s, cx + 0.5f * s, cy - 0.5f * s, stroke)
            }
            PadAction.BACK -> {
                c.drawLine(cx - 0.7f * s, cy, cx + 0.78f * s, cy, stroke)
                c.drawLine(cx - 0.2f * s, cy - 0.55f * s, cx - 0.78f * s, cy, stroke)
                c.drawLine(cx - 0.2f * s, cy + 0.55f * s, cx - 0.78f * s, cy, stroke)
            }
            PadAction.HOME -> {
                c.drawLine(cx - 0.9f * s, cy - 0.05f * s, cx, cy - 0.85f * s, stroke)
                c.drawLine(cx, cy - 0.85f * s, cx + 0.9f * s, cy - 0.05f * s, stroke)
                val p = Path().apply {
                    moveTo(cx - 0.66f * s, cy - 0.18f * s)
                    lineTo(cx - 0.66f * s, cy + 0.78f * s)
                    lineTo(cx + 0.66f * s, cy + 0.78f * s)
                    lineTo(cx + 0.66f * s, cy - 0.18f * s)
                }
                c.drawPath(p, stroke)
                c.drawRect(cx - 0.18f * s, cy + 0.25f * s, cx + 0.18f * s, cy + 0.78f * s, stroke)
            }
            PadAction.RECENTS -> {
                val r = RectF()
                r.set(cx - 0.85f * s, cy - 0.4f * s, cx + 0.45f * s, cy + 0.82f * s)
                c.drawRoundRect(r, 0.18f * s, 0.18f * s, stroke)
                r.set(cx - 0.45f * s, cy - 0.82f * s, cx + 0.85f * s, cy + 0.4f * s)
                c.drawRoundRect(r, 0.18f * s, 0.18f * s, stroke)
            }
            PadAction.SELECT -> {
                c.drawCircle(cx, cy, 0.85f * s, stroke)
                val p = Path().apply {
                    moveTo(cx - 0.42f * s, cy + 0.02f * s)
                    lineTo(cx - 0.1f * s, cy + 0.34f * s)
                    lineTo(cx + 0.46f * s, cy - 0.32f * s)
                }
                c.drawPath(p, stroke)
            }
            PadAction.NOTIFICATIONS -> {
                val p = Path().apply {
                    moveTo(cx - 0.62f * s, cy + 0.38f * s)
                    lineTo(cx - 0.5f * s, cy + 0.14f * s)
                    lineTo(cx - 0.5f * s, cy - 0.18f * s)
                    quadTo(cx - 0.5f * s, cy - 0.74f * s, cx, cy - 0.74f * s)
                    quadTo(cx + 0.5f * s, cy - 0.74f * s, cx + 0.5f * s, cy - 0.18f * s)
                    lineTo(cx + 0.5f * s, cy + 0.14f * s)
                    lineTo(cx + 0.62f * s, cy + 0.38f * s)
                    close()
                }
                c.drawPath(p, stroke)
                c.drawCircle(cx, cy + 0.64f * s, 0.14f * s, fill)
            }
            PadAction.QUICK_SETTINGS -> sliders(c, cx, cy, s, stroke, fill, 3)
            PadAction.OPEN_APP_SETTINGS -> sliders(c, cx, cy, s, stroke, fill, 2)
            PadAction.OPEN_SETTINGS -> {
                c.drawCircle(cx, cy, 0.36f * s, stroke)
                c.drawCircle(cx, cy, 0.12f * s, fill)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val ca = Math.cos(a).toFloat()
                    val sa = Math.sin(a).toFloat()
                    c.drawLine(cx + 0.56f * s * ca, cy + 0.56f * s * sa, cx + 0.86f * s * ca, cy + 0.86f * s * sa, stroke)
                }
            }
            PadAction.LOCK_SCREEN -> {
                val r = RectF(cx - 0.6f * s, cy - 0.1f * s, cx + 0.6f * s, cy + 0.82f * s)
                c.drawRoundRect(r, 0.16f * s, 0.16f * s, stroke)
                val a = RectF(cx - 0.38f * s, cy - 0.86f * s, cx + 0.38f * s, cy + 0.22f * s)
                c.drawArc(a, 180f, 180f, false, stroke)
                c.drawCircle(cx, cy + 0.3f * s, 0.12f * s, fill)
            }
            PadAction.QUICK_PANEL -> {
                val r = RectF(cx - 0.9f * s, cy - 0.55f * s, cx + 0.9f * s, cy + 0.5f * s)
                c.drawRoundRect(r, 0.24f * s, 0.24f * s, stroke)
                c.drawCircle(cx - 0.45f * s, cy - 0.02f * s, 0.13f * s, fill)
                c.drawCircle(cx, cy - 0.02f * s, 0.13f * s, fill)
                c.drawCircle(cx + 0.45f * s, cy - 0.02f * s, 0.13f * s, fill)
            }
            PadAction.RADIAL_MENU -> {
                c.drawCircle(cx, cy, 0.17f * s, fill)
                c.drawCircle(cx - 0.7f * s, cy, 0.15f * s, fill)
                c.drawCircle(cx + 0.7f * s, cy, 0.15f * s, fill)
                c.drawCircle(cx, cy - 0.7f * s, 0.15f * s, fill)
                c.drawCircle(cx, cy + 0.7f * s, 0.15f * s, fill)
            }
            PadAction.WIFI_PANEL -> {
                val base = cy + 0.55f * s
                c.drawCircle(cx, base, 0.14f * s, fill)
                val r = RectF()
                for (k in 0..2) {
                    val rr = (0.34f + k * 0.33f) * s
                    r.set(cx - rr, base - rr, cx + rr, base + rr)
                    c.drawArc(r, 225f, 90f, false, stroke)
                }
            }
            PadAction.BT_PANEL -> {
                val p = Path().apply {
                    moveTo(cx - 0.55f * s, cy + 0.5f * s)
                    lineTo(cx + 0.55f * s, cy - 0.5f * s)
                    lineTo(cx, cy - 0.95f * s)
                    lineTo(cx, cy + 0.95f * s)
                    lineTo(cx + 0.55f * s, cy + 0.5f * s)
                    lineTo(cx - 0.55f * s, cy - 0.5f * s)
                }
                c.drawPath(p, stroke)
            }
            else -> later(c, action, cx, cy, s, stroke, fill)
        }
    }

    private fun later(c: Canvas, a: PadAction, cx: Float, cy: Float, s: Float, stroke: Paint, fill: Paint) {
        when (a) {
            PadAction.MUTE_TOGGLE -> {
                speaker(c, cx, cy, s, fill)
                c.drawLine(cx + 0.3f * s, cy - 0.3f * s, cx + 0.8f * s, cy + 0.3f * s, stroke)
                c.drawLine(cx + 0.8f * s, cy - 0.3f * s, cx + 0.3f * s, cy + 0.3f * s, stroke)
            }
            PadAction.VOL_UP -> {
                speaker(c, cx, cy, s, fill)
                val r = RectF()
                for (k in 0..1) {
                    val rr = (0.36f + k * 0.32f) * s
                    r.set(cx - 0.02f * s - rr, cy - rr, cx - 0.02f * s + rr, cy + rr)
                    c.drawArc(r, -50f, 100f, false, stroke)
                }
            }
            PadAction.VOL_DOWN -> {
                speaker(c, cx, cy, s, fill)
                val rr = 0.42f * s
                val r = RectF(cx - rr, cy - rr, cx + rr, cy + rr)
                c.drawArc(r, -45f, 90f, false, stroke)
            }
            PadAction.SCREEN_AWAKE -> {
                val p = Path().apply {
                    moveTo(cx - 0.92f * s, cy)
                    quadTo(cx, cy - 0.92f * s, cx + 0.92f * s, cy)
                    quadTo(cx, cy + 0.92f * s, cx - 0.92f * s, cy)
                    close()
                }
                c.drawPath(p, stroke)
                c.drawCircle(cx, cy, 0.3f * s, fill)
            }
            PadAction.SCREENSHOT -> {
                val arm = 0.32f * s
                for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
                    val x = cx + sx * 0.84f * s
                    val y = cy + sy * 0.68f * s
                    c.drawLine(x, y, x - sx * arm, y, stroke)
                    c.drawLine(x, y, x, y - sy * arm, stroke)
                }
                c.drawCircle(cx, cy, 0.26f * s, fill)
            }
            PadAction.HIDE_PAD -> {
                c.drawLine(cx - 0.58f * s, cy - 0.3f * s, cx, cy + 0.28f * s, stroke)
                c.drawLine(cx + 0.58f * s, cy - 0.3f * s, cx, cy + 0.28f * s, stroke)
                c.drawLine(cx - 0.78f * s, cy + 0.72f * s, cx + 0.78f * s, cy + 0.72f * s, stroke)
            }
            PadAction.FLASHLIGHT -> {
                val r = RectF(cx - 0.24f * s, cy - 0.12f * s, cx + 0.24f * s, cy + 0.78f * s)
                c.drawRoundRect(r, 0.1f * s, 0.1f * s, fill)
                val p = Path().apply {
                    moveTo(cx - 0.42f * s, cy - 0.56f * s)
                    lineTo(cx + 0.42f * s, cy - 0.56f * s)
                    lineTo(cx + 0.28f * s, cy - 0.12f * s)
                    lineTo(cx - 0.28f * s, cy - 0.12f * s)
                    close()
                }
                c.drawPath(p, fill)
                c.drawLine(cx, cy - 0.64f * s, cx, cy - 0.95f * s, stroke)
                c.drawLine(cx - 0.58f * s, cy - 0.56f * s, cx - 0.78f * s, cy - 0.78f * s, stroke)
                c.drawLine(cx + 0.58f * s, cy - 0.56f * s, cx + 0.78f * s, cy - 0.78f * s, stroke)
            }
            PadAction.SPLIT_SCREEN -> {
                val r = RectF()
                r.set(cx - 0.8f * s, cy - 0.85f * s, cx + 0.8f * s, cy - 0.1f * s)
                c.drawRoundRect(r, 0.15f * s, 0.15f * s, stroke)
                r.set(cx - 0.8f * s, cy + 0.1f * s, cx + 0.8f * s, cy + 0.85f * s)
                c.drawRoundRect(r, 0.15f * s, 0.15f * s, stroke)
            }
            PadAction.POWER_DIALOG -> {
                val r = RectF(cx - 0.66f * s, cy - 0.56f * s, cx + 0.66f * s, cy + 0.76f * s)
                c.drawArc(r, 315f, 270f, false, stroke)
                c.drawLine(cx, cy - 0.88f * s, cx, cy - 0.05f * s, stroke)
            }
            PadAction.OPEN_APP -> {
                val r = RectF()
                val g = 0.06f * s
                val h = 0.42f * s
                for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
                    val x0 = cx + (if (sx < 0) -h - g else g)
                    val y0 = cy + (if (sy < 0) -h - g else g)
                    r.set(x0, y0, x0 + h * 2, y0 + h * 2)
                    c.drawRoundRect(r, 0.14f * s, 0.14f * s, fill)
                }
            }
            PadAction.MEDIA_PLAY_PAUSE -> {
                val p = Path().apply {
                    moveTo(cx - 0.8f * s, cy - 0.52f * s)
                    lineTo(cx - 0.8f * s, cy + 0.52f * s)
                    lineTo(cx - 0.12f * s, cy)
                    close()
                }
                c.drawPath(p, fill)
                c.drawRect(cx + 0.16f * s, cy - 0.52f * s, cx + 0.36f * s, cy + 0.52f * s, fill)
                c.drawRect(cx + 0.56f * s, cy - 0.52f * s, cx + 0.76f * s, cy + 0.52f * s, fill)
            }
            PadAction.MEDIA_NEXT -> {
                val p = Path().apply {
                    moveTo(cx - 0.72f * s, cy - 0.52f * s)
                    lineTo(cx - 0.72f * s, cy + 0.52f * s)
                    lineTo(cx + 0.04f * s, cy)
                    close()
                }
                c.drawPath(p, fill)
                c.drawRect(cx + 0.36f * s, cy - 0.52f * s, cx + 0.58f * s, cy + 0.52f * s, fill)
            }
            PadAction.MEDIA_PREV -> {
                val p = Path().apply {
                    moveTo(cx + 0.72f * s, cy - 0.52f * s)
                    lineTo(cx + 0.72f * s, cy + 0.52f * s)
                    lineTo(cx - 0.04f * s, cy)
                    close()
                }
                c.drawPath(p, fill)
                c.drawRect(cx - 0.58f * s, cy - 0.52f * s, cx - 0.36f * s, cy + 0.52f * s, fill)
            }
            PadAction.SCREEN_RECORD -> {
                val r = RectF(cx - 0.86f * s, cy - 0.46f * s, cx + 0.3f * s, cy + 0.46f * s)
                c.drawRoundRect(r, 0.18f * s, 0.18f * s, stroke)
                val p = Path().apply {
                    moveTo(cx + 0.3f * s, cy - 0.06f * s)
                    lineTo(cx + 0.86f * s, cy - 0.38f * s)
                    lineTo(cx + 0.86f * s, cy + 0.38f * s)
                    lineTo(cx + 0.3f * s, cy + 0.06f * s)
                    close()
                }
                c.drawPath(p, stroke)
                c.drawCircle(cx - 0.28f * s, cy, 0.19f * s, fill)
            }
            PadAction.BRIGHT_UP -> sun(c, cx, cy, s, stroke, fill, true)
            PadAction.BRIGHT_DOWN -> sun(c, cx, cy, s, stroke, fill, false)
            PadAction.AUTO_BRIGHTNESS -> {
                val r = RectF(cx - 0.7f * s, cy - 0.7f * s, cx + 0.7f * s, cy + 0.7f * s)
                c.drawCircle(cx, cy, 0.7f * s, stroke)
                c.drawArc(r, -90f, 180f, true, fill)
                for (i in intArrayOf(0, 90, 180, 270)) {
                    val a = Math.toRadians(i.toDouble())
                    val ca = Math.cos(a).toFloat()
                    val sa = Math.sin(a).toFloat()
                    c.drawLine(cx + 0.86f * s * ca, cy + 0.86f * s * sa, cx + 0.95f * s * ca, cy + 0.95f * s * sa, stroke)
                }
            }
            PadAction.AUTO_ROTATE -> {
                val p = Path().apply {
                    addRoundRect(RectF(cx - 0.36f * s, cy - 0.66f * s, cx + 0.36f * s, cy + 0.66f * s), 0.12f * s, 0.12f * s, Path.Direction.CW)
                }
                c.save()
                c.rotate(-25f, cx, cy)
                c.drawPath(p, stroke)
                c.restore()
                c.drawLine(cx - 0.9f * s, cy - 0.45f * s, cx - 0.62f * s, cy - 0.45f * s, stroke)
                c.drawLine(cx + 0.9f * s, cy + 0.45f * s, cx + 0.62f * s, cy + 0.45f * s, stroke)
                c.drawLine(cx - 0.9f * s, cy - 0.45f * s, cx - 0.75f * s, cy - 0.62f * s, stroke)
                c.drawLine(cx - 0.9f * s, cy - 0.45f * s, cx - 0.75f * s, cy - 0.28f * s, stroke)
                c.drawLine(cx + 0.9f * s, cy + 0.45f * s, cx + 0.75f * s, cy + 0.62f * s, stroke)
                c.drawLine(cx + 0.9f * s, cy + 0.45f * s, cx + 0.75f * s, cy + 0.28f * s, stroke)
            }
            else -> {}
        }
    }

    private fun sliders(c: Canvas, cx: Float, cy: Float, s: Float, stroke: Paint, fill: Paint, rows: Int) {
        val cols = floatArrayOf(cx - 0.34f * s, cx + 0.34f * s, cx - 0.02f * s)
        for (i in 0 until rows) {
            val y = if (rows == 3) cy + (i - 1) * 0.52f * s else cy + (i - 0.5f) * 0.6f * s
            val kx = cols[i % cols.size]
            val gap = 0.28f * s
            c.drawLine(cx - 0.86f * s, y, kx - gap, y, stroke)
            c.drawLine(kx + gap, y, cx + 0.86f * s, y, stroke)
            c.drawCircle(kx, y, 0.17f * s, fill)
        }
    }

    private fun speaker(c: Canvas, cx: Float, cy: Float, s: Float, fill: Paint) {
        val p = Path().apply {
            moveTo(cx - 0.75f * s, cy - 0.22f * s)
            lineTo(cx - 0.42f * s, cy - 0.22f * s)
            lineTo(cx - 0.02f * s, cy - 0.62f * s)
            lineTo(cx - 0.02f * s, cy + 0.62f * s)
            lineTo(cx - 0.42f * s, cy + 0.22f * s)
            lineTo(cx - 0.75f * s, cy + 0.22f * s)
            close()
        }
        c.drawPath(p, fill)
    }

    private fun sun(c: Canvas, cx: Float, cy: Float, s: Float, stroke: Paint, fill: Paint, plus: Boolean) {
        c.drawCircle(cx, cy, 0.5f * s, stroke)
        c.drawLine(cx - 0.24f * s, cy, cx + 0.24f * s, cy, stroke)
        if (plus) c.drawLine(cx, cy - 0.24f * s, cx, cy + 0.24f * s, stroke)
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val ca = Math.cos(a).toFloat()
            val sa = Math.sin(a).toFloat()
            c.drawLine(cx + 0.66f * s * ca, cy + 0.66f * s * sa, cx + 0.9f * s * ca, cy + 0.9f * s * sa, stroke)
        }
    }
}
