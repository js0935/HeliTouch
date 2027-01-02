// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** 可綁定動作的觸發方式：五向 + 長按 + 雙擊 */
enum class Trigger { CENTER, UP, DOWN, LEFT, RIGHT, LONG_PRESS, DOUBLE_TAP }

object Prefs {
    private const val FILE = "pad"

    const val KEY_SIZE = "size_dp"
    const val KEY_ALPHA = "alpha"
    const val KEY_COLOR = "pad_color"
    const val KEY_X = "x"
    const val KEY_Y = "y"
    const val KEY_X_LAND = "x_land"
    const val KEY_Y_LAND = "y_land"
    const val KEY_HAPTICS = "haptics"
    const val KEY_SNAP_EDGE = "snap_edge"
    const val KEY_HIDE_LOCK = "hide_lock"
    const val KEY_KEYBOARD_AVOID = "keyboard_avoid"
    const val KEY_PANEL_TIMEOUT = "panel_timeout"
    const val KEY_PANEL_POSITION = "panel_position"
    const val KEY_PANEL_ITEMS = "panel_items"
    const val KEY_RADIAL_ITEMS = "radial_items"
    const val KEY_HIDDEN_APPS = "hidden_apps"
    const val KEY_PROFILE_APPS = "profile_apps"
    const val KEY_TARGET_APP = "target_app"
    const val KEY_THEME = "theme"
    const val KEY_LANGUAGE = "language"

    const val MIN_SIZE = 56
    const val MAX_SIZE = 140
    const val MIN_ALPHA = 0.3f
    const val MAX_ALPHA = 1.0f
    const val DEFAULT_ALPHA = 0.8f
    const val MAX_PANEL_ITEMS = 9
    const val MAX_RADIAL_ITEMS = 6

    /** 預設圓圈顏色：石墨灰 */
    val DEFAULT_COLOR: Int = 0xFF202124.toInt()

    fun get(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** 預設映射：點擊＝返回、右＝選擇鍵、上＝收起、左＝首頁、下＝快捷面板、長按＝HeliTouch 設定、雙擊＝無 */
    fun defaultFor(t: Trigger): PadAction = when (t) {
        Trigger.CENTER -> PadAction.BACK
        Trigger.RIGHT -> PadAction.SELECT
        Trigger.UP -> PadAction.HIDE_PAD
        Trigger.LEFT -> PadAction.HOME
        Trigger.DOWN -> PadAction.QUICK_PANEL
        Trigger.LONG_PRESS -> PadAction.OPEN_APP_SETTINGS
        Trigger.DOUBLE_TAP -> PadAction.NONE
    }

    /** 全域動作（pkg 有給時先看該 App 的情境覆寫） */
    fun action(ctx: Context, t: Trigger, pkg: String? = null): PadAction {
        val p = get(ctx)
        if (pkg != null) {
            val ov = p.getString(overrideKey(pkg, t), null)
            if (ov != null) runCatching { PadAction.valueOf(ov) }.getOrNull()?.let { return it }
        }
        val s = p.getString("act_${t.name}", null)
            ?: return defaultFor(t)
        return runCatching { PadAction.valueOf(s) }.getOrDefault(defaultFor(t))
    }

    fun setAction(ctx: Context, t: Trigger, a: PadAction) {
        get(ctx).edit().putString("act_${t.name}", a.name).apply()
    }

    /* ---------- App 情境規則 ---------- */

    private fun overrideKey(pkg: String, t: Trigger) = "profile_${pkg}_${t.name}"

    fun override(ctx: Context, pkg: String, t: Trigger): PadAction? =
        get(ctx).getString(overrideKey(pkg, t), null)
            ?.let { runCatching { PadAction.valueOf(it) }.getOrNull() }

    fun setOverride(ctx: Context, pkg: String, t: Trigger, a: PadAction?) {
        val e = get(ctx).edit()
        if (a == null) e.remove(overrideKey(pkg, t)) else e.putString(overrideKey(pkg, t), a.name)
        e.apply()
    }

    fun profileApps(ctx: Context): Set<String> =
        (get(ctx).getStringSet(KEY_PROFILE_APPS, emptySet()) ?: emptySet()).toSet()

    fun addProfile(ctx: Context, pkg: String) {
        get(ctx).edit().putStringSet(KEY_PROFILE_APPS, profileApps(ctx) + pkg).apply()
    }

    fun removeProfile(ctx: Context, pkg: String) {
        val e = get(ctx).edit().putStringSet(KEY_PROFILE_APPS, profileApps(ctx) - pkg)
        Trigger.values().forEach { e.remove(overrideKey(pkg, it)) }
        e.apply()
    }

    /* ---------- 外觀 ---------- */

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

    /* ---------- 位置（直向／橫向分開記憶） ---------- */

    fun position(ctx: Context, landscape: Boolean): Pair<Int, Int>? {
        val p = get(ctx)
        val kx = if (landscape) KEY_X_LAND else KEY_X
        val ky = if (landscape) KEY_Y_LAND else KEY_Y
        if (!p.contains(kx) || !p.contains(ky)) return null
        return p.getInt(kx, 0) to p.getInt(ky, 0)
    }

    fun savePosition(ctx: Context, landscape: Boolean, x: Int, y: Int) {
        val e = get(ctx).edit()
        if (landscape) e.putInt(KEY_X_LAND, x).putInt(KEY_Y_LAND, y)
        else e.putInt(KEY_X, x).putInt(KEY_Y, y)
        e.apply()
    }

    fun resetPosition(ctx: Context) {
        get(ctx).edit().remove(KEY_X).remove(KEY_Y).remove(KEY_X_LAND).remove(KEY_Y_LAND).apply()
    }

    /* ---------- 體驗選項 ---------- */

    /** 觸覺回饋：0 關、1 標準、2 強 */
    fun haptics(ctx: Context): Int = get(ctx).getInt(KEY_HAPTICS, 1).coerceIn(0, 2)
    fun setHaptics(ctx: Context, v: Int) = get(ctx).edit().putInt(KEY_HAPTICS, v.coerceIn(0, 2)).apply()

    fun snapEdge(ctx: Context): Boolean = get(ctx).getBoolean(KEY_SNAP_EDGE, true)
    fun setSnapEdge(ctx: Context, v: Boolean) = get(ctx).edit().putBoolean(KEY_SNAP_EDGE, v).apply()

    fun hideOnLock(ctx: Context): Boolean = get(ctx).getBoolean(KEY_HIDE_LOCK, true)
    fun setHideOnLock(ctx: Context, v: Boolean) = get(ctx).edit().putBoolean(KEY_HIDE_LOCK, v).apply()

    fun keyboardAvoid(ctx: Context): Boolean = get(ctx).getBoolean(KEY_KEYBOARD_AVOID, true)
    fun setKeyboardAvoid(ctx: Context, v: Boolean) = get(ctx).edit().putBoolean(KEY_KEYBOARD_AVOID, v).apply()

    fun panelTimeout(ctx: Context): Int = get(ctx).getInt(KEY_PANEL_TIMEOUT, 6).coerceIn(2, 15)
    fun setPanelTimeout(ctx: Context, v: Int) =
        get(ctx).edit().putInt(KEY_PANEL_TIMEOUT, v.coerceIn(2, 15)).apply()

    /** "bottom"（預設）或 "top" */
    fun panelPosition(ctx: Context): String = get(ctx).getString(KEY_PANEL_POSITION, "bottom") ?: "bottom"
    fun setPanelPosition(ctx: Context, v: String) = get(ctx).edit().putString(KEY_PANEL_POSITION, v).apply()

    /** 主題："system"（預設）／"light"／"dark" */
    fun theme(ctx: Context): String = get(ctx).getString(KEY_THEME, "system") ?: "system"
    fun setTheme(ctx: Context, v: String) = get(ctx).edit().putString(KEY_THEME, v).apply()

    /** 語言："zh-TW"（預設）／"en"／"zh-CN" */
    fun language(ctx: Context): String = get(ctx).getString(KEY_LANGUAGE, "zh-TW") ?: "zh-TW"
    fun setLanguage(ctx: Context, v: String) = get(ctx).edit().putString(KEY_LANGUAGE, v).apply()

    fun targetApp(ctx: Context): String = get(ctx).getString(KEY_TARGET_APP, "") ?: ""
    fun setTargetApp(ctx: Context, pkg: String) = get(ctx).edit().putString(KEY_TARGET_APP, pkg).apply()

    fun hiddenApps(ctx: Context): Set<String> =
        (get(ctx).getStringSet(KEY_HIDDEN_APPS, emptySet()) ?: emptySet()).toSet()

    fun setHiddenApps(ctx: Context, set: Set<String>) =
        get(ctx).edit().putStringSet(KEY_HIDDEN_APPS, set).apply()

    /* ---------- 快捷面板／徑向選單項目 ---------- */

    fun defaultPanelItems(): List<PadAction> = listOf(
        PadAction.WIFI_PANEL, PadAction.BT_PANEL, PadAction.MUTE_TOGGLE, PadAction.VOL_UP,
        PadAction.SCREEN_AWAKE, PadAction.SCREENSHOT, PadAction.OPEN_SETTINGS
    )

    fun defaultRadialItems(): List<PadAction> = listOf(
        PadAction.BACK, PadAction.HOME, PadAction.RECENTS,
        PadAction.SCREENSHOT, PadAction.FLASHLIGHT, PadAction.QUICK_PANEL
    )

    private fun parseActions(s: String?): List<PadAction> =
        s?.split(',')?.mapNotNull { runCatching { PadAction.valueOf(it.trim()) }.getOrNull() }
            ?.filter { it != PadAction.NONE }?.distinct() ?: emptyList()

    private fun encodeActions(list: List<PadAction>) = list.joinToString(",") { it.name }

    fun panelItems(ctx: Context): List<PadAction> {
        val p = get(ctx)
        if (!p.contains(KEY_PANEL_ITEMS)) return defaultPanelItems()
        return parseActions(p.getString(KEY_PANEL_ITEMS, "")).take(MAX_PANEL_ITEMS)
    }

    fun setPanelItems(ctx: Context, list: List<PadAction>) {
        get(ctx).edit().putString(KEY_PANEL_ITEMS, encodeActions(list.take(MAX_PANEL_ITEMS))).apply()
    }

    fun radialItems(ctx: Context): List<PadAction> {
        val p = get(ctx)
        if (!p.contains(KEY_RADIAL_ITEMS)) return defaultRadialItems()
        return parseActions(p.getString(KEY_RADIAL_ITEMS, "")).take(MAX_RADIAL_ITEMS)
    }

    fun setRadialItems(ctx: Context, list: List<PadAction>) {
        get(ctx).edit().putString(KEY_RADIAL_ITEMS, encodeActions(list.take(MAX_RADIAL_ITEMS))).apply()
    }

    /* ---------- 備份／還原（JSON，保留型別） ---------- */

    fun exportJson(ctx: Context): String {
        val root = JSONObject()
        root.put("app", "HeliTouch")
        root.put("version", 1)
        val entries = JSONObject()
        for ((k, v) in get(ctx).all) {
            val o = JSONObject()
            when (v) {
                is Boolean -> { o.put("t", "b"); o.put("v", v) }
                is Int -> { o.put("t", "i"); o.put("v", v) }
                is Long -> { o.put("t", "l"); o.put("v", v) }
                is Float -> { o.put("t", "f"); o.put("v", v.toDouble()) }
                is String -> { o.put("t", "s"); o.put("v", v) }
                is Set<*> -> {
                    val a = JSONArray()
                    v.forEach { a.put(it.toString()) }
                    o.put("t", "ss"); o.put("v", a)
                }
                else -> continue
            }
            entries.put(k, o)
        }
        root.put("entries", entries)
        return root.toString(2)
    }

    /** 匯入備份（整份取代目前設定）；回傳匯入的項目數 */
    fun importJson(ctx: Context, text: String): Int {
        val root = JSONObject(text)
        if (root.optString("app") != "HeliTouch") throw IllegalArgumentException("not a HeliTouch backup")
        val entries = root.getJSONObject("entries")
        val ed = get(ctx).edit().clear()
        var n = 0
        val keys = entries.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val o = entries.getJSONObject(k)
            when (o.getString("t")) {
                "b" -> ed.putBoolean(k, o.getBoolean("v"))
                "i" -> ed.putInt(k, o.getInt("v"))
                "l" -> ed.putLong(k, o.getLong("v"))
                "f" -> ed.putFloat(k, o.getDouble("v").toFloat())
                "s" -> ed.putString(k, o.getString("v"))
                "ss" -> {
                    val a = o.getJSONArray("v")
                    val set = HashSet<String>()
                    for (i in 0 until a.length()) set.add(a.getString(i))
                    ed.putStringSet(k, set)
                }
                else -> continue
            }
            n++
        }
        if (!ed.commit()) throw IllegalStateException("commit failed")
        return n
    }
}
