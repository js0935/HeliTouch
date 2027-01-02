// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

/**
 * 徑向展開選單：以懸浮球為錨點環狀排列捷徑，按住拖向目標放開即可執行。
 * - 由 ActionExecutor（可觸控全螢幕視窗）或 PadView 長按接手（FLAG_NOT_TOUCHABLE + 轉發座標）操作。
 * - 環的中心會被夾在安全區內，懸浮球靠邊時選單不會超出畫面。
 * - 選取方式：手指移到某個圖示附近（距離最近且在門檻內）即選取；放開執行，選取為空則取消。
 */
class RadialMenuView(
    ctx: Context,
    private val actions: List<PadAction>,
    anchorX: Float,
    anchorY: Float,
    private val safeL: Int,
    private val safeT: Int,
    private val safeR: Int,
    private val safeB: Int,
    tint: Int,
    /** true：長按開啟（需先拖動才開始選取，避免一打開就誤選）；false：可觸控視窗 */
    private val requireDrag: Boolean,
    private val onPick: (PadAction) -> Unit,
    private val onCancel: () -> Unit,
    private val onTick: () -> Unit
) : View(ctx) {

    private val density = resources.displayMetrics.density
    private val radius = 94f * density
    private val itemR = 22f * density
    private val iconS = 19f * density

    /** 選取門檻：手指與圖示中心距離小於此值才算選取 */
    private val selectDist = radius * 0.64f
    /** 長按模式：手指回到錨點附近（中心死區）就取消選取 */
    private val deadZone = radius * 0.40f
    /** 外圍需要的空間（環半徑＋圖示半徑＋描邊） */
    private val extent = radius + itemR + 4f * density

    private val centerX: Float
    private val centerY: Float

    init {
        val minX = safeL + extent
        val maxX = safeR - extent
        val minY = safeT + extent
        val maxY = safeB - extent
        centerX = if (maxX >= minX) anchorX.coerceIn(minX, maxX) else (safeL + safeR) / 2f
        centerY = if (maxY >= minY) anchorY.coerceIn(minY, maxY) else (safeT + safeB) / 2f
    }

    private val iconColor = if (luminance(tint) > 0.6f) 0xFF202124.toInt() else Color.WHITE

    private val bgSel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (tint and 0x00FFFFFF) or (0xF2 shl 24) }
    private val bgUnsel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (tint and 0x00FFFFFF) or (0xC8 shl 24) }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = iconColor; style = Paint.Style.STROKE; strokeWidth = 2.4f * density
    }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = iconColor; style = Paint.Style.STROKE; strokeWidth = 2.2f * density
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = iconColor; style = Paint.Style.FILL }
    private val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (tint and 0x00FFFFFF) or (0xF2 shl 24) }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = iconColor
        textAlign = Paint.Align.CENTER
        textSize = 13f * resources.displayMetrics.scaledDensity
    }
    private val rect = RectF()

    private val n = actions.size
    private val angles = FloatArray(n) { -90f + it * 360f / n.coerceAtLeast(1) }
    private val xs = FloatArray(n)
    private val ys = FloatArray(n)

    init {
        for (i in 0 until n) {
            val a = Math.toRadians(angles[i].toDouble())
            xs[i] = centerX + radius * Math.cos(a).toFloat()
            ys[i] = centerY + radius * Math.sin(a).toFloat()
        }
    }

    private val startX = anchorX
    private val startY = anchorY
    private var selected = -1
    private var done = false

    /** 以「最接近的圖示」判定選取；太遠、或長按模式還在錨點死區內就回 -1 */
    private fun indexAt(x: Float, y: Float): Int {
        if (n == 0) return -1
        if (requireDrag && hypot(x - startX, y - startY) < deadZone) return -1
        var best = -1
        var bestD = selectDist
        for (i in 0 until n) {
            val d = hypot(x - xs[i], y - ys[i])
            if (d < bestD) {
                bestD = d
                best = i
            }
        }
        return best
    }

    fun updatePointer(x: Float, y: Float) {
        if (done) return
        val i = indexAt(x, y)
        if (i != selected) {
            selected = i
            invalidate()
            if (i >= 0) onTick()
        }
    }

    fun finishPointer(x: Float, y: Float, commit: Boolean) {
        if (done) return
        updatePointer(x, y)
        done = true
        val a = actions.getOrNull(selected)
        if (commit && a != null) onPick(a) else onCancel()
    }

    override fun onDraw(c: Canvas) {
        for (i in 0 until n) {
            val x = xs[i]
            val y = ys[i]
            val sel = i == selected
            c.drawCircle(x, y, itemR, if (sel) bgSel else bgUnsel)
            if (sel) c.drawCircle(x, y, itemR + 3f * density, ring)
            ActionIcons.draw(c, actions[i], x, y, iconS, stroke, fill)
        }
        // 中央顯示目前選取的動作名稱
        val label = actions.getOrNull(selected)?.label(context) ?: return
        val tw = text.measureText(label)
        val pillW = tw + 30f * density
        val pillH = 32f * density
        rect.set(centerX - pillW / 2f, centerY - pillH / 2f, centerX + pillW / 2f, centerY + pillH / 2f)
        c.drawRoundRect(rect, pillH / 2f, pillH / 2f, pill)
        val baseline = centerY - (text.descent() + text.ascent()) / 2f
        c.drawText(label, centerX, baseline, text)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // 可觸控模式：直接點圖示即選取（不需拖動）
                updatePointer(e.rawX, e.rawY)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updatePointer(e.rawX, e.rawY)
                return true
            }
            MotionEvent.ACTION_UP -> {
                finishPointer(e.rawX, e.rawY, true)
                return true
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_OUTSIDE -> {
                finishPointer(e.rawX, e.rawY, false)
                return true
            }
        }
        return super.onTouchEvent(e)
    }
}
