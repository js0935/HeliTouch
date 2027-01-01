package com.helitouch.pad

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val FILE = "pad"

    const val KEY_SIZE = "size_dp"
    const val KEY_ALPHA = "alpha"
    const val KEY_COLOR = "pad_color"
    const val KEY_X = "x"
    const val KEY_Y = "y"

    const val MIN_SIZE = 56
    const val MAX_SIZE = 140
    const val MIN_ALPHA = 0.3f
    const val MAX_ALPHA = 1.0f
    const val DEFAULT_ALPHA = 0.8f

    /** 預設圓圈顏色：石墨灰 */
    val DEFAULT_COLOR: Int = 0xFF202124.toInt()

    fun get(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** 預設映射：點擊＝返回、右＝選擇鍵、上＝收起、左＝首頁、下＝快捷面板 */
    fun defaultFor(d: Direction): PadAction = when (d) {
        Direction.CENTER -> PadAction.BACK
        Direction.RIGHT -> PadAction.SELECT
        Direction.UP -> PadAction.HIDE_PAD
        Direction.LEFT -> PadAction.HOME
        Direction.DOWN -> PadAction.QUICK_PANEL
    }

    fun action(ctx: Context, d: Direction): PadAction {
        val s = get(ctx).getString("act_${d.name}", null) ?: return defaultFor(d)
        return runCatching { PadAction.valueOf(s) }.getOrDefault(defaultFor(d))
    }

    fun setAction(ctx: Context, d: Direction, a: PadAction) {
        get(ctx).edit().putString("act_${d.name}", a.name).apply()
    }

    fun sizeDp(ctx: Context): Int =
        get(ctx).getInt(KEY_SIZE, 88).coerceIn(MIN_SIZE, MAX_SIZE)

    fun setSizeDp(ctx: Context, v: Int) {
        get(ctx).edit().putInt(KEY_SIZE, v.coerceIn(MIN_SIZE, MAX_SIZE)).apply()
    }

    fun alpha(ctx: Context): Float =
        get(ctx).getFloat(KEY_ALPHA, DEFAULT_ALPHA).coerceIn(MIN_ALPHA, MAX_ALPHA)

    fun setAlpha(ctx: Context, v: Float) {
        get(ctx).edit().putFloat(KEY_ALPHA, v.coerceIn(MIN_ALPHA, MAX_ALPHA)).apply()
    }

    /** 圓圈顏色（ARGB，透明色會強制轉成不透明；透明度交給 alpha 滑桿） */
    fun color(ctx: Context): Int =
        get(ctx).getInt(KEY_COLOR, DEFAULT_COLOR) or 0xFF000000.toInt()

    fun setColor(ctx: Context, argb: Int) {
        get(ctx).edit().putInt(KEY_COLOR, argb or 0xFF000000.toInt()).apply()
    }
}
