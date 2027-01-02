// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 圓圈顏色預設色票 */
private val PAD_COLOR_PRESETS = intArrayOf(
    0xFF202124.toInt(), 0xFFFFFFFF.toInt(), 0xFFE53935.toInt(), 0xFFFB8C00.toInt(), 0xFFFDD835.toInt(),
    0xFF43A047.toInt(), 0xFF00ACC1.toInt(), 0xFF1E88E5.toInt(), 0xFF8E24AA.toInt(), 0xFFD81B60.toInt()
)
private val PAD_COLOR_NAMES_TW = arrayOf("石墨灰", "白", "紅", "橘", "黃", "綠", "青", "藍", "紫", "桃紅")
private val PAD_COLOR_NAMES_EN = arrayOf(
    "Graphite", "White", "Red", "Orange", "Yellow", "Green", "Cyan", "Blue", "Purple", "Pink"
)
private val PAD_COLOR_NAMES_CN = arrayOf("石墨灰", "白", "红", "橘", "黄", "绿", "青", "蓝", "紫", "桃红")

private fun paletteName(ctx: Context, idx: Int): String = when (Prefs.language(ctx)) {
    "en" -> PAD_COLOR_NAMES_EN[idx]
    "zh-CN" -> PAD_COLOR_NAMES_CN[idx]
    else -> PAD_COLOR_NAMES_TW[idx]
}

private fun hapticsLabel(ctx: Context, v: Int): String = when (v) {
    0 -> tr(ctx, "關", "Off", "关")
    2 -> tr(ctx, "強", "Strong", "强")
    else -> tr(ctx, "標準", "Normal", "标准")
}

@Composable
fun AppearanceSection(ctx: Context, t: Int, refresh: () -> Unit) {
    var size by remember(t) { mutableStateOf(Prefs.sizeDp(ctx)) }
    var alpha by remember(t) { mutableStateOf(Prefs.alpha(ctx)) }
    var padColor by remember(t) { mutableStateOf(Prefs.color(ctx)) }
    val startHsv = remember(t) {
        FloatArray(3).also { AndroidColor.colorToHSV(padColor, it) }
    }
    var hue by remember(t) { mutableStateOf(startHsv[0]) }
    var sat by remember(t) { mutableStateOf(startHsv[1]) }
    var bri by remember(t) { mutableStateOf(startHsv[2]) }

    fun saveColor(argb: Int) {
        val c = argb or 0xFF000000.toInt()
        padColor = c
        Prefs.setColor(ctx, c)
    }

    fun saveHsv(h: Float, s: Float, v: Float) {
        saveColor(AndroidColor.HSVToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s, v)))
    }

    SectionTitle(tr(ctx, "外觀與語言", "Appearance & language", "外观与语言"))

    ChoiceDropdown(
        text = tr(ctx, "主題：", "Theme: ", "主题：") + when (Prefs.theme(ctx)) {
            "light" -> tr(ctx, "淺色", "Light", "浅色")
            "dark" -> tr(ctx, "深色", "Dark", "深色")
            else -> tr(ctx, "跟隨系統", "System", "跟随系统")
        },
        options = listOf(
            "system" to tr(ctx, "跟隨系統", "System", "跟随系统"),
            "light" to tr(ctx, "淺色", "Light", "浅色"),
            "dark" to tr(ctx, "深色", "Dark", "深色")
        ),
        onSelect = { Prefs.setTheme(ctx, it); refresh() }
    )
    Spacer(Modifier.height(4.dp))
    ChoiceDropdown(
        text = tr(ctx, "語言：", "Language: ", "语言：") + when (Prefs.language(ctx)) {
            "en" -> "English"
            "zh-CN" -> "简体中文"
            else -> "繁體中文"
        },
        options = listOf("zh-TW" to "繁體中文", "en" to "English", "zh-CN" to "简体中文"),
        onSelect = { Prefs.setLanguage(ctx, it); refresh() }
    )

    Spacer(Modifier.height(8.dp))
    Text(
        tr(ctx, "球大小 ${size}dp", "Pad size ${size}dp", "球大小 ${size}dp"),
        style = MaterialTheme.typography.bodyMedium
    )
    Slider(
        value = size.toFloat(),
        onValueChange = { v ->
            size = v.toInt()
            Prefs.setSizeDp(ctx, size)
        },
        valueRange = Prefs.MIN_SIZE.toFloat()..Prefs.MAX_SIZE.toFloat(),
        modifier = Modifier.padding(horizontal = 32.dp)
    )

    Text(
        tr(ctx, "透明度 ${"%.2f".format(alpha)}", "Opacity ${"%.2f".format(alpha)}", "透明度 ${"%.2f".format(alpha)}"),
        style = MaterialTheme.typography.bodyMedium
    )
    Slider(
        value = alpha,
        onValueChange = { v ->
            alpha = v
            Prefs.setAlpha(ctx, v)
        },
        valueRange = Prefs.MIN_ALPHA..Prefs.MAX_ALPHA,
        modifier = Modifier.padding(horizontal = 32.dp)
    )

    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            tr(ctx, "圓圈顏色  #%06X".format(padColor and 0xFFFFFF), "Pad color  #%06X".format(padColor and 0xFFFFFF), "圆圈颜色  #%06X".format(padColor and 0xFFFFFF)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(padColor))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        )
    }
    Spacer(Modifier.height(4.dp))

    PAD_COLOR_PRESETS.indices.chunked(5).forEach { row ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            row.forEach { idx ->
                val c = PAD_COLOR_PRESETS[idx]
                val selected = (padColor and 0xFFFFFF) == (c and 0xFFFFFF)
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                        .semantics {
                            contentDescription = tr(
                                ctx,
                                "顏色：${paletteName(ctx, idx)}",
                                "Color: ${paletteName(ctx, idx)}",
                                "颜色：${paletteName(ctx, idx)}"
                            )
                        }
                        .clickable {
                            saveColor(c)
                            val h = FloatArray(3)
                            AndroidColor.colorToHSV(c, h)
                            hue = h[0]; sat = h[1]; bri = h[2]
                        }
                        .padding(if (selected) 4.dp else 5.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(1.dp, Color(0x22000000), CircleShape)
                )
            }
        }
    }

    Spacer(Modifier.height(4.dp))
    Text(tr(ctx, "色相 ${hue.toInt()}°", "Hue ${hue.toInt()}°", "色相 ${hue.toInt()}°"), style = MaterialTheme.typography.bodySmall)
    Slider(
        value = hue,
        onValueChange = { v -> hue = v; saveHsv(hue, sat, bri) },
        valueRange = 0f..360f,
        modifier = Modifier.padding(horizontal = 32.dp)
    )
    Text(tr(ctx, "飽和度 ${(sat * 100).toInt()}%", "Saturation ${(sat * 100).toInt()}%", "饱和度 ${(sat * 100).toInt()}%"), style = MaterialTheme.typography.bodySmall)
    Slider(
        value = sat,
        onValueChange = { v -> sat = v; saveHsv(hue, sat, bri) },
        valueRange = 0f..1f,
        modifier = Modifier.padding(horizontal = 32.dp)
    )
    Text(tr(ctx, "亮度 ${(bri * 100).toInt()}%", "Brightness ${(bri * 100).toInt()}%", "亮度 ${(bri * 100).toInt()}%"), style = MaterialTheme.typography.bodySmall)
    Slider(
        value = bri,
        onValueChange = { v -> bri = v; saveHsv(hue, sat, bri) },
        valueRange = 0f..1f,
        modifier = Modifier.padding(horizontal = 32.dp)
    )
}

@Composable
fun ActionsSection(ctx: Context, t: Int, refresh: () -> Unit) {
    SectionTitle(tr(ctx, "觸發動作（7 種）", "Trigger actions (7)", "触发动作（7 种）"))

    Trigger.values().forEach { trig ->
        val cur = remember(t, trig) { Prefs.action(ctx, trig) }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(trig.label(ctx), Modifier.weight(1f))
            ChoiceDropdown(
                text = cur.label(ctx),
                options = PadAction.values().map { it to it.label(ctx) },
                onSelect = {
                    Prefs.setAction(ctx, trig, it)
                    refresh()
                }
            )
            TextButton(onClick = { ActionExecutor.perform(ctx, cur) }) {
                Text(tr(ctx, "測", "Test", "测"))
            }
        }
    }

    Text(
        tr(
            ctx,
            "長按預設開啟此設定頁；雙擊預設為「無」（不延遲單擊返回）。把長按或雙擊改成「徑向選單」，或設為任一動作即可。雙擊啟用後，單擊會延遲約 0.3 秒以分辨雙擊。",
            "Long press opens these settings by default; double tap defaults to None (so a single tap is never delayed). Assign Radial menu or any action to long press / double tap. When double tap is enabled, single taps wait ~0.3s to distinguish them.",
            "长按默认打开此设置页；双击默认为“无”（不延迟单击返回）。把长按或双击改成“径向菜单”，或设为任一动作即可。双击启用后，单击会延迟约 0.3 秒以分辨双击。"
        ),
        style = MaterialTheme.typography.bodySmall
    )

    Spacer(Modifier.height(8.dp))
    val apps = rememberLaunchableApps(ctx)
    var showTarget by remember { mutableStateOf(false) }
    val targetPkg = remember(t) { Prefs.targetApp(ctx) }
    val targetName = remember(t, apps) {
        apps.firstOrNull { it.pkg == targetPkg }?.label ?: if (targetPkg.isEmpty()) "" else targetPkg
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            tr(ctx, "「開啟 App」動作的目標", "Target for the Open app action", "“打开应用”动作的目标"),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium
        )
        OutlinedButton(onClick = { showTarget = true }) {
            Text(targetName.ifEmpty { tr(ctx, "選擇 App", "Pick app", "选择应用") })
        }
    }
    if (showTarget) {
        AppPickerDialog(
            title = tr(ctx, "選擇要開啟的 App", "Pick an app to open", "选择要打开的应用"),
            apps = apps,
            multi = false,
            initialSelected = setOf(targetPkg),
            cancelText = tr(ctx, "取消", "Cancel", "取消"),
            confirmText = tr(ctx, "完成", "Done", "完成"),
            emptyText = tr(ctx, "找不到可啟動的 App", "No launchable apps found", "找不到可启动的应用"),
            onDismiss = { showTarget = false },
            onConfirm = { set ->
                set.firstOrNull()?.let { Prefs.setTargetApp(ctx, it) }
                showTarget = false
                refresh()
            }
        )
    }
}

@Composable
fun PanelSection(ctx: Context, t: Int, refresh: () -> Unit) {
    var items by remember(t) { mutableStateOf(Prefs.panelItems(ctx)) }
    var timeout by remember(t) { mutableStateOf(Prefs.panelTimeout(ctx)) }
    var pos by remember(t) { mutableStateOf(Prefs.panelPosition(ctx)) }

    SectionTitle(tr(ctx, "快捷面板", "Quick panel", "快捷面板"))
    Text(
        tr(
            ctx,
            "下滑懸浮球彈出的純圖示列；可自由排序、增減，最多 ${Prefs.MAX_PANEL_ITEMS} 項，所有動作都有對應圖示。",
            "The icon-only row shown on swipe down; reorder, add or remove up to ${Prefs.MAX_PANEL_ITEMS} actions. Every action has its own icon.",
            "下滑悬浮球弹出的纯图标列；可自由排序、增减，最多 ${Prefs.MAX_PANEL_ITEMS} 项，所有动作都有对应图标。"
        ),
        style = MaterialTheme.typography.bodySmall
    )
    Spacer(Modifier.height(4.dp))
    ActionListEditor(ctx, items, Prefs.MAX_PANEL_ITEMS) {
        items = it
        Prefs.setPanelItems(ctx, it)
    }

    Spacer(Modifier.height(8.dp))
    Text(
        tr(ctx, "面板顯示 ${timeout} 秒", "Panel stays ${timeout}s", "面板显示 ${timeout} 秒"),
        style = MaterialTheme.typography.bodyMedium
    )
    Slider(
        value = timeout.toFloat(),
        onValueChange = { v ->
            timeout = v.roundToInt().coerceIn(2, 15)
            Prefs.setPanelTimeout(ctx, timeout)
        },
        valueRange = 2f..15f,
        steps = 12,
        modifier = Modifier.padding(horizontal = 32.dp)
    )

    ChoiceDropdown(
        text = tr(ctx, "顯示位置：", "Position: ", "显示位置：") + if (pos == "top") {
            tr(ctx, "頂部", "Top", "顶部")
        } else {
            tr(ctx, "底部", "Bottom", "底部")
        },
        options = listOf("bottom" to tr(ctx, "底部", "Bottom", "底部"), "top" to tr(ctx, "頂部", "Top", "顶部")),
        onSelect = { pos = it; Prefs.setPanelPosition(ctx, it) }
    )
    Spacer(Modifier.height(4.dp))
    Text(
        tr(ctx, "面板為純圖示列；長按圖示可顯示動作名稱。", "Icons only; long-press an icon to see its action name.", "面板为纯图标列；长按图标可显示动作名称。"),
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
fun RadialSection(ctx: Context, t: Int, refresh: () -> Unit) {
    var items by remember(t) { mutableStateOf(Prefs.radialItems(ctx)) }
    SectionTitle(tr(ctx, "徑向選單", "Radial menu", "径向菜单"))
    Text(
        tr(
            ctx,
            "把任一觸發（建議長按或雙擊）設為「徑向選單」；按住圓圈後拖向環形圖示放開即執行，拖回中心放開取消。最多 ${Prefs.MAX_RADIAL_ITEMS} 項，中央會顯示目前選取的動作名稱。",
            "Assign Radial menu to any trigger (long press or double tap recommended). Hold the pad, flick to a ring item and release to run it; release near the center to cancel. Up to ${Prefs.MAX_RADIAL_ITEMS} items; the selected action name appears in the center.",
            "把任一触发（建议长按或双击）设为“径向菜单”；按住圆圈后拖向环形图标放开即执行，拖回中心放开取消。最多 ${Prefs.MAX_RADIAL_ITEMS} 项，中央会显示当前选中的动作名称。"
        ),
        style = MaterialTheme.typography.bodySmall
    )
    Spacer(Modifier.height(4.dp))
    ActionListEditor(ctx, items, Prefs.MAX_RADIAL_ITEMS) {
        items = it
        Prefs.setRadialItems(ctx, it)
    }
}

@Composable
fun AutomationSection(ctx: Context, t: Int, refresh: () -> Unit) {
    SectionTitle(tr(ctx, "自動化與手勢", "Automation & gestures", "自动化与手势"))

    var keyboardAvoid by remember(t) { mutableStateOf(Prefs.keyboardAvoid(ctx)) }
    SwitchRow(
        tr(ctx, "鍵盤彈出時自動上移", "Move up when keyboard opens", "键盘弹出时自动上移"),
        keyboardAvoid
    ) { v -> keyboardAvoid = v; Prefs.setKeyboardAvoid(ctx, v) }

    var hideLock by remember(t) { mutableStateOf(Prefs.hideOnLock(ctx)) }
    SwitchRow(
        tr(ctx, "鎖屏時隱藏懸浮球", "Hide on lock screen", "锁屏时隐藏悬浮球"),
        hideLock
    ) { v -> hideLock = v; Prefs.setHideOnLock(ctx, v) }

    var snapEdge by remember(t) { mutableStateOf(Prefs.snapEdge(ctx)) }
    SwitchRow(
        tr(ctx, "拖曳後吸附左右邊緣", "Snap to left/right edge after drag", "拖动后吸附左右边缘"),
        snapEdge
    ) { v -> snapEdge = v; Prefs.setSnapEdge(ctx, v) }

    var haptics by remember(t) { mutableStateOf(Prefs.haptics(ctx)) }
    ChoiceDropdown(
        text = tr(ctx, "觸覺回饋：", "Haptics: ", "触觉反馈：") + hapticsLabel(ctx, haptics),
        options = listOf(0 to hapticsLabel(ctx, 0), 1 to hapticsLabel(ctx, 1), 2 to hapticsLabel(ctx, 2)),
        onSelect = { haptics = it; Prefs.setHaptics(ctx, it) }
    )

    Spacer(Modifier.height(8.dp))
    val apps = rememberLaunchableApps(ctx)
    var hidden by remember(t) { mutableStateOf(Prefs.hiddenApps(ctx)) }
    var showHidden by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            tr(ctx, "在指定 App 中自動隱藏", "Auto-hide in selected apps", "在指定应用中自动隐藏"),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium
        )
        OutlinedButton(onClick = { showHidden = true }) {
            Text(
                tr(ctx, "選擇 App（${hidden.size}）", "Pick apps (${hidden.size})", "选择应用（${hidden.size}）")
            )
        }
    }
    if (hidden.isNotEmpty()) {
        val names = hidden.map { p -> apps.firstOrNull { it.pkg == p }?.label ?: p }.sorted()
        Text(
            tr(ctx, "目前隱藏：", "Hidden in: ", "当前隐藏：") + names.joinToString("、"),
            style = MaterialTheme.typography.bodySmall
        )
    }
    if (showHidden) {
        AppPickerDialog(
            title = tr(ctx, "選擇要隱藏懸浮球的 App", "Hide the pad in these apps", "选择要隐藏悬浮球的应用"),
            apps = apps,
            multi = true,
            initialSelected = hidden,
            cancelText = tr(ctx, "取消", "Cancel", "取消"),
            confirmText = tr(ctx, "套用", "Apply", "应用"),
            emptyText = tr(ctx, "找不到可啟動的 App", "No launchable apps found", "找不到可启动的应用"),
            onDismiss = { showHidden = false },
            onConfirm = { set ->
                hidden = set
                Prefs.setHiddenApps(ctx, set)
                showHidden = false
                refresh()
            }
        )
    }

    Spacer(Modifier.height(6.dp))
    Text(
        tr(
            ctx,
            "位置會依直向／橫向分開記住，並避開狀態列、導覽列與瀏海；鍵盤讓位、鎖屏隱藏與指定 App 隱藏需要無障礙服務開啟。",
            "Position is remembered separately for portrait and landscape, kept clear of status/navigation bars and cutouts. Keyboard avoidance, lock-screen hiding and per-app hiding need the accessibility service.",
            "位置会按竖屏/横屏分别记住，并避开状态栏、导航栏与刘海；键盘让位、锁屏隐藏与指定应用隐藏需要无障碍服务开启。"
        ),
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
fun ProfilesSection(ctx: Context, t: Int, refresh: () -> Unit) {
    SectionTitle(tr(ctx, "App 情境規則", "Per-app rules", "应用情境规则"))
    Text(
        tr(
            ctx,
            "為個別 App 覆寫任一種觸發動作（例如在閱讀 App 把「向右滑」改成音量+）；未覆寫的觸發沿用全域設定。",
            "Override any trigger for individual apps (e.g. make swipe right Volume + in a reading app). Triggers without an override use the global setting.",
            "为个别应用覆写任一种触发动作（例如在阅读应用把“向右滑”改成音量+）；未覆写的触发沿用全局设置。"
        ),
        style = MaterialTheme.typography.bodySmall
    )

    val apps = rememberLaunchableApps(ctx)
    val profiles = remember(t) { Prefs.profileApps(ctx).sorted() }
    var picker by remember { mutableStateOf(false) }

    fun appName(pkg: String) = apps.firstOrNull { it.pkg == pkg }?.label ?: pkg

    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (profiles.isEmpty()) tr(ctx, "尚未加入任何 App 規則", "No app rules yet", "尚未添加任何应用规则")
            else tr(ctx, "已設定 ${profiles.size} 個 App", "${profiles.size} app(s) configured", "已设置 ${profiles.size} 个应用"),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium
        )
        OutlinedButton(onClick = { picker = true }) {
            Text(tr(ctx, "＋ 加入 App", "+ Add app", "＋ 添加应用"))
        }
    }

    profiles.forEach { pkg ->
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(appName(pkg), style = MaterialTheme.typography.titleSmall)
                    Text(
                        pkg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = {
                    Prefs.removeProfile(ctx, pkg)
                    refresh()
                }) {
                    Text(tr(ctx, "移除", "Remove", "移除"))
                }
            }
            Trigger.values().forEach { trig ->
                val cur = Prefs.override(ctx, pkg, trig)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        trig.label(ctx),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    ChoiceDropdown(
                        text = cur?.label(ctx) ?: tr(ctx, "沿用全域", "Use global", "沿用全局"),
                        options = listOf<Pair<PadAction?, String>>(
                            null to tr(ctx, "沿用全域（預設）", "Use global (default)", "沿用全局（默认）")
                        ) + PadAction.values().map { it as PadAction? to it.label(ctx) },
                        onSelect = { a ->
                            Prefs.setOverride(ctx, pkg, trig, a)
                            refresh()
                        }
                    )
                }
            }
        }
    }

    if (picker) {
        val existing = profiles.toSet()
        AppPickerDialog(
            title = tr(ctx, "選擇要加入規則的 App", "Pick an app for a rule", "选择要添加规则的应用"),
            apps = apps.filter { it.pkg !in existing },
            multi = false,
            initialSelected = emptySet(),
            cancelText = tr(ctx, "取消", "Cancel", "取消"),
            confirmText = tr(ctx, "完成", "Done", "完成"),
            emptyText = tr(ctx, "所有 App 都已加入", "All apps already added", "所有应用都已添加"),
            onDismiss = { picker = false },
            onConfirm = { set ->
                set.firstOrNull()?.let { Prefs.addProfile(ctx, it) }
                picker = false
                refresh()
            }
        )
    }
}

@Composable
fun BackupSection(ctx: Context, t: Int, refresh: () -> Unit) {
    SectionTitle(tr(ctx, "備份與還原", "Backup & restore", "备份与还原"))

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: android.net.Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(Prefs.exportJson(ctx).toByteArray(Charsets.UTF_8))
            }
            android.widget.Toast.makeText(
                ctx,
                tr(ctx, "備份已匯出", "Backup exported", "备份已导出"),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        } catch (e: Throwable) {
            android.widget.Toast.makeText(
                ctx,
                tr(ctx, "匯出失敗：${e.message}", "Export failed: ${e.message}", "导出失败：${e.message}"),
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: android.net.Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val text = ctx.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: throw IllegalStateException("empty file")
            val n = Prefs.importJson(ctx, text)
            PadHostHolder.current?.reloadFromPrefs()
            android.widget.Toast.makeText(
                ctx,
                tr(ctx, "已還原 $n 個設定項目", "Restored $n settings", "已还原 $n 个设置项"),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            refresh()
        } catch (e: Throwable) {
            android.widget.Toast.makeText(
                ctx,
                tr(ctx, "還原失敗：${e.message}", "Restore failed: ${e.message}", "还原失败：${e.message}"),
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    Text(
        tr(
            ctx,
            "所有設定（外觀、7 種觸發、面板與徑向選單項目、自動化、App 規則）可匯出成 JSON 檔，換機或重裝後匯入即可還原。",
            "All settings (appearance, 7 triggers, panel and radial items, automation, app rules) can be exported to a JSON file and restored after switching or reinstalling.",
            "所有设置（外观、7 种触发、面板与径向菜单项目、自动化、应用规则）可导出为 JSON 文件，换机或重装后导入即可还原。"
        ),
        style = MaterialTheme.typography.bodySmall
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { exportLauncher.launch("helitouch-backup.json") }) {
            Text(tr(ctx, "匯出備份", "Export backup", "导出备份"))
        }
        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
            Text(tr(ctx, "匯入還原", "Import / restore", "导入还原"))
        }
    }
}

@Composable
fun UpdateSection(ctx: Context, t: Int, refresh: () -> Unit) {
    val scope = rememberCoroutineScope()
    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val current = remember(t) { Updater.currentVersion(ctx) }
    var checking by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<Updater.ReleaseInfo?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(-1) }
    var file by remember { mutableStateOf<java.io.File?>(null) }
    val canInstall = Updater.canInstall(ctx)

    fun startDownload(rel: Updater.ReleaseInfo) {
        val url = rel.apkUrl ?: return
        downloading = true
        progress = 0
        error = null
        scope.launch {
            try {
                val f = Updater.download(ctx, url) { p -> mainHandler.post { progress = p } }
                file = f
                downloading = false
                if (Updater.canInstall(ctx)) {
                    Updater.install(ctx, f)
                } else {
                    error = tr(
                        ctx,
                        "下載完成，請允許「安裝未知應用程式」後按「安裝更新」",
                        "Downloaded. Allow installing unknown apps, then tap Install update",
                        "下载完成，请允许“安装未知应用”后按“安装更新”"
                    )
                }
            } catch (e: Throwable) {
                downloading = false
                error = tr(
                    ctx,
                    "下載失敗：${e.message}",
                    "Download failed: ${e.message}",
                    "下载失败：${e.message}"
                )
            }
        }
    }

    fun check() {
        checking = true
        error = null
        info = null
        file = null
        progress = -1
        scope.launch {
            try {
                info = Updater.fetchLatest()
            } catch (e: Throwable) {
                error = tr(
                    ctx,
                    "檢查失敗：${e.message}",
                    "Check failed: ${e.message}",
                    "检查失败：${e.message}"
                )
            } finally {
                checking = false
            }
        }
    }

    SectionTitle(tr(ctx, "檢查更新", "Check for updates", "检查更新"))
    Text(
        tr(ctx, "目前版本 v$current", "Current version v$current", "当前版本 v$current"),
        style = MaterialTheme.typography.bodyMedium
    )
    Spacer(Modifier.height(6.dp))
    Button(onClick = { check() }, enabled = !checking && !downloading) {
        Text(
            if (checking) tr(ctx, "檢查中…", "Checking…", "检查中…")
            else tr(ctx, "檢查更新", "Check for updates", "检查更新")
        )
    }

    val rel = info
    if (rel != null) {
        val newer = Updater.isNewer(rel.version, current)
        Spacer(Modifier.height(8.dp))
        Text(
            tr(
                ctx,
                "最新版本 v${rel.version}",
                "Latest version v${rel.version}",
                "最新版本 v${rel.version}"
            ),
            style = MaterialTheme.typography.bodyMedium
        )
        if (!newer) {
            Text(
                tr(ctx, "已是最新版本", "You're on the latest version", "已是最新版本"),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Text(
                tr(
                    ctx,
                    "有新版本 v${rel.version} 可更新",
                    "New version v${rel.version} is available",
                    "有新版本 v${rel.version} 可更新"
                ),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
            if (rel.notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    rel.notes.take(1500),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            when {
                downloading -> {
                    Text(
                        if (progress >= 0) tr(ctx, "下載中 $progress%", "Downloading $progress%", "下载中 $progress%")
                        else tr(ctx, "下載中…", "Downloading…", "下载中…"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (progress >= 0) {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                file != null -> {
                    Button(onClick = {
                        val f = file
                        if (f != null) {
                            if (Updater.canInstall(ctx)) Updater.install(ctx, f)
                            else Updater.openInstallPermissionSettings(ctx)
                        }
                    }) {
                        Text(tr(ctx, "安裝更新", "Install update", "安装更新"))
                    }
                }
                rel.apkUrl == null -> {
                    Text(
                        tr(
                            ctx,
                            "此版本沒有附 APK，請到 Release 頁面下載",
                            "No APK attached to this release — open the release page",
                            "此版本没有附 APK，请到 Release 页面下载"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                else -> {
                    Button(onClick = {
                        if (!Updater.canInstall(ctx)) {
                            Updater.openInstallPermissionSettings(ctx)
                        } else {
                            startDownload(rel)
                        }
                    }) {
                        Text(tr(ctx, "下載並安裝", "Download & install", "下载并安装"))
                    }
                }
            }
            if (!canInstall) {
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        ctx,
                        "需要允許 HeliTouch「安裝未知應用程式」才能安裝更新。",
                        "Allow HeliTouch to install unknown apps to install the update.",
                        "需要允许 HeliTouch“安装未知应用”才能安装更新。"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = { Updater.openInstallPermissionSettings(ctx) }) {
                    Text(tr(ctx, "開啟安裝權限", "Open install permission", "打开安装权限"))
                }
            }
        }
        if (rel.htmlUrl.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = { Updater.openReleasePage(ctx, rel.htmlUrl) }) {
                Text(tr(ctx, "開啟 Release 頁面", "Open release page", "打开 Release 页面"))
            }
        }
    }
    if (error != null) {
        Spacer(Modifier.height(4.dp))
        Text(
            error ?: "",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
