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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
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
private fun SoftDivider() {
    HorizontalDivider(
        Modifier.padding(vertical = 2.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )
}

@OptIn(ExperimentalLayoutApi::class)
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

    SectionCard(
        title = tr(ctx, "外觀與語言", "Appearance & language", "外观与语言"),
        subtitle = tr(
            ctx,
            "調整懸浮球的大小、透明度、顏色，以及主題與語言",
            "Tune the pad size, opacity, color, theme and language",
            "调整悬浮球的大小、透明度、颜色，以及主题与语言"
        )
    ) {
        Text(
            tr(ctx, "主題", "Theme", "主题"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        SegmentedControl(
            options = listOf(
                "system" to tr(ctx, "跟隨系統", "System", "跟随系统"),
                "light" to tr(ctx, "淺色", "Light", "浅色"),
                "dark" to tr(ctx, "深色", "Dark", "深色")
            ),
            selected = Prefs.theme(ctx),
            onSelect = { Prefs.setTheme(ctx, it); refresh() }
        )

        Spacer(Modifier.height(12.dp))
        Text(
            tr(ctx, "語言", "Language", "语言"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        SegmentedControl(
            options = listOf("zh-TW" to "繁體中文", "en" to "English", "zh-CN" to "简体中文"),
            selected = Prefs.language(ctx),
            onSelect = { Prefs.setLanguage(ctx, it); refresh() }
        )

        Spacer(Modifier.height(14.dp))
        ValueSlider(
            label = tr(ctx, "球大小", "Pad size", "球大小"),
            valueText = "$size dp",
            value = size.toFloat(),
            range = Prefs.MIN_SIZE.toFloat()..Prefs.MAX_SIZE.toFloat(),
            onChange = { v ->
                size = v.roundToInt()
                Prefs.setSizeDp(ctx, size)
            }
        )
        Spacer(Modifier.height(4.dp))
        ValueSlider(
            label = tr(ctx, "透明度", "Opacity", "透明度"),
            valueText = "%.2f".format(alpha),
            value = alpha,
            range = Prefs.MIN_ALPHA..Prefs.MAX_ALPHA,
            onChange = { v ->
                alpha = v
                Prefs.setAlpha(ctx, v)
            }
        )

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    tr(ctx, "圓圈顏色", "Pad color", "圆圈颜色"),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "#%06X".format(padColor and 0xFFFFFF),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(padColor))
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
        }
        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PAD_COLOR_PRESETS.forEachIndexed { idx, c ->
                val selected = (padColor and 0xFFFFFF) == (c and 0xFFFFFF)
                Box(
                    Modifier
                        .size(44.dp)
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

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                ValueSlider(
                    label = tr(ctx, "色相", "Hue", "色相"),
                    valueText = "${hue.toInt()}°",
                    value = hue,
                    range = 0f..360f,
                    onChange = { v -> hue = v; saveHsv(hue, sat, bri) }
                )
                ValueSlider(
                    label = tr(ctx, "飽和度", "Saturation", "饱和度"),
                    valueText = "${(sat * 100).toInt()}%",
                    value = sat,
                    range = 0f..1f,
                    onChange = { v -> sat = v; saveHsv(hue, sat, bri) }
                )
                ValueSlider(
                    label = tr(ctx, "亮度", "Brightness", "亮度"),
                    valueText = "${(bri * 100).toInt()}%",
                    value = bri,
                    range = 0f..1f,
                    onChange = { v -> bri = v; saveHsv(hue, sat, bri) }
                )
            }
        }
    }
}

@Composable
fun ActionsSection(ctx: Context, t: Int, refresh: () -> Unit) {
    val apps = rememberLaunchableApps(ctx)
    var showTarget by remember { mutableStateOf(false) }
    val targetPkg = remember(t) { Prefs.targetApp(ctx) }
    val targetName = remember(t, apps) {
        apps.firstOrNull { it.pkg == targetPkg }?.label ?: if (targetPkg.isEmpty()) "" else targetPkg
    }

    SectionCard(
        title = tr(ctx, "手勢與動作", "Gestures & actions", "手势与动作"),
        subtitle = tr(
            ctx,
            "7 種觸發都能改綁任一種動作，右側「測」可立即試用",
            "All 7 triggers can be remapped to any action — tap Test to try it",
            "7 种触发都能改绑任一种动作，右侧“测”可立即试用"
        )
    ) {
        Trigger.values().forEachIndexed { idx, trig ->
            if (idx > 0) SoftDivider()
            val cur = remember(t, trig) { Prefs.action(ctx, trig) }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    ActionIcon(cur, MaterialTheme.colorScheme.primary, Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    trig.label(ctx),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                ChoiceDropdown(
                    text = cur.label(ctx),
                    options = PadAction.values().map { it to it.label(ctx) },
                    onSelect = {
                        Prefs.setAction(ctx, trig, it)
                        refresh()
                    },
                    modifier = Modifier.widthIn(max = 150.dp)
                )
                Spacer(Modifier.width(6.dp))
                OutlinedButton(
                    onClick = { ActionExecutor.perform(ctx, cur) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Text(tr(ctx, "測", "Test", "测"), style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        SoftDivider()
        Spacer(Modifier.height(4.dp))
        SettingRow(
            title = tr(ctx, "「開啟 App」的目標", "Target for the Open app action", "“打开应用”动作的目标"),
            subtitle = targetName.ifEmpty { tr(ctx, "尚未選擇 App", "No app selected", "尚未选择应用") }
        ) {
            OutlinedButton(
                onClick = { showTarget = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(tr(ctx, "選擇 App", "Pick app", "选择应用"))
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                tr(
                    ctx,
                    "長按預設開啟此設定頁；雙擊預設為「無」（不延遲單擊返回）。把長按或雙擊改成「徑向選單」，或設為任一動作即可。雙擊啟用後，單擊會延遲約 0.3 秒以分辨雙擊。",
                    "Long press opens these settings by default; double tap defaults to None (so a single tap is never delayed). Assign Radial menu or any action to long press / double tap. When double tap is enabled, single taps wait ~0.3s to distinguish them.",
                    "长按默认打开此设置页；双击默认为“无”（不延迟单击返回）。把长按或双击改成“径向菜单”，或设为任一动作即可。双击启用后，单击会延迟约 0.3 秒以分辨双击。"
                ),
                Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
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

    SectionCard(
        title = tr(ctx, "快捷面板", "Quick panel", "快捷面板"),
        subtitle = tr(
            ctx,
            "下滑懸浮球彈出的純圖示列；可自由排序、增減，最多 ${Prefs.MAX_PANEL_ITEMS} 項",
            "The icon-only row shown on swipe down; reorder, add or remove up to ${Prefs.MAX_PANEL_ITEMS} actions",
            "下滑悬浮球弹出的纯图标列；可自由排序、增减，最多 ${Prefs.MAX_PANEL_ITEMS} 项"
        )
    ) {
        ActionListEditor(ctx, items, Prefs.MAX_PANEL_ITEMS) {
            items = it
            Prefs.setPanelItems(ctx, it)
        }

        Spacer(Modifier.height(10.dp))
        ValueSlider(
            label = tr(ctx, "面板顯示時間", "Panel stays", "面板显示时间"),
            valueText = "$timeout ${tr(ctx, "秒", "s", "秒")}",
            value = timeout.toFloat(),
            range = 2f..15f,
            steps = 12,
            onChange = { v ->
                timeout = v.roundToInt().coerceIn(2, 15)
                Prefs.setPanelTimeout(ctx, timeout)
            }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            tr(ctx, "顯示位置", "Position", "显示位置"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        SegmentedControl(
            options = listOf(
                "bottom" to tr(ctx, "底部", "Bottom", "底部"),
                "top" to tr(ctx, "頂部", "Top", "顶部")
            ),
            selected = pos,
            onSelect = {
                pos = it
                Prefs.setPanelPosition(ctx, it)
            }
        )
        Spacer(Modifier.height(8.dp))
        Text(
            tr(
                ctx,
                "面板為純圖示列；長按圖示可顯示動作名稱，點面板外或逾時自動收起。",
                "Icons only; long-press an icon to see its action name. Tap outside or wait for the timeout to dismiss.",
                "面板为纯图标列；长按图标可显示动作名称，点面板外或超时自动收起。"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun RadialSection(ctx: Context, t: Int, refresh: () -> Unit) {
    var items by remember(t) { mutableStateOf(Prefs.radialItems(ctx)) }

    SectionCard(
        title = tr(ctx, "徑向選單", "Radial menu", "径向菜单"),
        subtitle = tr(
            ctx,
            "把任一觸發（建議長按或雙擊）設為「徑向選單」；按住圓圈拖向環形圖示放開即執行，最多 ${Prefs.MAX_RADIAL_ITEMS} 項",
            "Assign Radial menu to any trigger (long press or double tap recommended). Hold the pad, flick to a ring item and release; up to ${Prefs.MAX_RADIAL_ITEMS} items",
            "把任一触发（建议长按或双击）设为“径向菜单”；按住圆圈拖向环形图标放开即执行，最多 ${Prefs.MAX_RADIAL_ITEMS} 项"
        )
    ) {
        ActionListEditor(ctx, items, Prefs.MAX_RADIAL_ITEMS) {
            items = it
            Prefs.setRadialItems(ctx, it)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tr(
                ctx,
                "拖回中心附近放開可取消；選取時中央會顯示目前選取的動作名稱。",
                "Release near the center to cancel; the selected action name appears in the center.",
                "拖回中心附近放开可取消；选中时中央会显示当前选中的动作名称。"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AutomationSection(ctx: Context, t: Int, refresh: () -> Unit) {
    val apps = rememberLaunchableApps(ctx)
    var keyboardAvoid by remember(t) { mutableStateOf(Prefs.keyboardAvoid(ctx)) }
    var hideLock by remember(t) { mutableStateOf(Prefs.hideOnLock(ctx)) }
    var snapEdge by remember(t) { mutableStateOf(Prefs.snapEdge(ctx)) }
    var haptics by remember(t) { mutableStateOf(Prefs.haptics(ctx)) }
    var hidden by remember(t) { mutableStateOf(Prefs.hiddenApps(ctx)) }
    var showHidden by remember { mutableStateOf(false) }

    SectionCard(
        title = tr(ctx, "自動化與手勢", "Automation & gestures", "自动化与手势"),
        subtitle = tr(
            ctx,
            "讓懸浮球配合你的使用習慣自動調整",
            "Let the pad adapt to how you use your phone",
            "让悬浮球配合你的使用习惯自动调整"
        )
    ) {
        SwitchRow(
            title = tr(ctx, "鍵盤彈出時自動上移", "Move up when keyboard opens", "键盘弹出时自动上移"),
            subtitle = tr(ctx, "偵測輸入法視窗，把懸浮球移到鍵盤上方", "Detect the IME window and move the pad above it", "检测输入法窗口，把悬浮球移到键盘上方"),
            checked = keyboardAvoid
        ) { v -> keyboardAvoid = v; Prefs.setKeyboardAvoid(ctx, v) }
        SoftDivider()
        SwitchRow(
            title = tr(ctx, "鎖屏時隱藏懸浮球", "Hide on lock screen", "锁屏时隐藏悬浮球"),
            subtitle = tr(ctx, "螢幕關閉或鎖屏時隱藏，解鎖後自動恢復", "Hide while the screen is off or locked, restore on unlock", "屏幕关闭或锁屏时隐藏，解锁后自动恢复"),
            checked = hideLock
        ) { v -> hideLock = v; Prefs.setHideOnLock(ctx, v) }
        SoftDivider()
        SwitchRow(
            title = tr(ctx, "拖曳後吸附左右邊緣", "Snap to left/right edge after drag", "拖动后吸附左右边缘"),
            subtitle = tr(ctx, "放開後自動吸附到最近的左右邊緣", "Snap to the nearest side after you let go", "放开后自动吸附到最近的左右边缘"),
            checked = snapEdge
        ) { v -> snapEdge = v; Prefs.setSnapEdge(ctx, v) }

        SoftDivider()
        SettingRow(
            title = tr(ctx, "觸覺回饋", "Haptics", "触觉反馈"),
            subtitle = tr(ctx, "操作時震動回饋的強度", "Vibration strength for gestures", "操作时震动反馈的强度")
        ) {
            SegmentedControl(
                options = listOf(
                    0 to hapticsLabel(ctx, 0),
                    1 to hapticsLabel(ctx, 1),
                    2 to hapticsLabel(ctx, 2)
                ),
                selected = haptics,
                onSelect = { haptics = it; Prefs.setHaptics(ctx, it) },
                modifier = Modifier.width(190.dp)
            )
        }

        SoftDivider()
        SettingRow(
            title = tr(ctx, "在指定 App 中自動隱藏", "Auto-hide in selected apps", "在指定应用中自动隐藏"),
            subtitle = if (hidden.isEmpty()) tr(ctx, "未選擇任何 App", "No apps selected", "未选择任何应用")
            else hidden.map { p -> apps.firstOrNull { it.pkg == p }?.label ?: p }.sorted().joinToString("、")
        ) {
            OutlinedButton(
                onClick = { showHidden = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(tr(ctx, "選擇 App（${hidden.size}）", "Pick apps (${hidden.size})", "选择应用（${hidden.size}）"))
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                tr(
                    ctx,
                    "位置會依直向／橫向分開記住，並避開狀態列、導覽列與瀏海；鍵盤讓位、鎖屏隱藏與指定 App 隱藏需要無障礙服務開啟。",
                    "Position is remembered separately for portrait and landscape, kept clear of status bars, navigation bars and cutouts. Keyboard avoidance, lock-screen hiding and per-app hiding need the accessibility service.",
                    "位置会按竖屏/横屏分别记住，并避开状态栏、导航栏与刘海；键盘让位、锁屏隐藏与指定应用隐藏需要无障碍服务开启。"
                ),
                Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
}

@Composable
fun ProfilesSection(ctx: Context, t: Int, refresh: () -> Unit) {
    val apps = rememberLaunchableApps(ctx)
    val profiles = remember(t) { Prefs.profileApps(ctx).sorted() }
    var picker by remember { mutableStateOf(false) }

    fun appName(pkg: String) = apps.firstOrNull { it.pkg == pkg }?.label ?: pkg

    SectionCard(
        title = tr(ctx, "App 情境規則", "Per-app rules", "应用情境规则"),
        subtitle = tr(
            ctx,
            "為個別 App 覆寫任一種觸發動作；未覆寫的觸發沿用全域設定",
            "Override any trigger for individual apps; triggers without an override use the global setting",
            "为个别应用覆写任一种触发动作；未覆写的触发沿用全局设置"
        )
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (profiles.isEmpty()) tr(ctx, "尚未加入任何 App 規則", "No app rules yet", "尚未添加任何应用规则")
                else tr(ctx, "已設定 ${profiles.size} 個 App", "${profiles.size} app(s) configured", "已设置 ${profiles.size} 个应用"),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(
                onClick = { picker = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(tr(ctx, "＋ 加入 App", "+ Add app", "＋ 添加应用"))
            }
        }

        profiles.forEach { pkg ->
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(appName(pkg), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                            Text(tr(ctx, "移除", "Remove", "移除"), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Trigger.values().forEachIndexed { i, trig ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        val cur = Prefs.override(ctx, pkg, trig)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
                                },
                                modifier = Modifier.widthIn(max = 160.dp)
                            )
                        }
                    }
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

    SectionCard(
        title = tr(ctx, "備份與還原", "Backup & restore", "备份与还原"),
        subtitle = tr(
            ctx,
            "所有設定（外觀、7 種觸發、面板與徑向選單、自動化、App 規則）可匯出成 JSON，換機或重裝後匯入還原",
            "Export all settings (appearance, 7 triggers, panel and radial items, automation, app rules) to JSON and restore them after switching or reinstalling",
            "所有设置（外观、7 种触发、面板与径向菜单、自动化、应用规则）可导出为 JSON，换机或重装后导入还原"
        )
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(
                onClick = { exportLauncher.launch("helitouch-backup.json") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(tr(ctx, "匯出備份", "Export backup", "导出备份"))
            }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(tr(ctx, "匯入還原", "Import / restore", "导入还原"))
            }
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

    SectionCard(
        title = tr(ctx, "檢查更新", "Check for updates", "检查更新"),
        subtitle = tr(
            ctx,
            "從 GitHub Releases 取得最新版本，直接下載並安裝",
            "Fetch the latest version from GitHub Releases, download and install it directly",
            "从 GitHub Releases 获取最新版本，直接下载并安装"
        )
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    tr(ctx, "目前版本", "Current version", "当前版本"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "v$current",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Button(
                onClick = { check() },
                enabled = !checking && !downloading,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                if (checking) {
                    CircularProgressIndicator(
                        Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (checking) tr(ctx, "檢查中…", "Checking…", "检查中…")
                    else tr(ctx, "檢查更新", "Check for updates", "检查更新")
                )
            }
        }

        val rel = info
        if (rel != null) {
            val newer = Updater.isNewer(rel.version, current)
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (newer) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr(ctx, "最新版本", "Latest version", "最新版本"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "v${rel.version}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.weight(1f))
                        StatusPill(
                            if (newer) tr(ctx, "有新版本", "Update available", "有新版本")
                            else tr(ctx, "已是最新", "Up to date", "已是最新"),
                            good = !newer
                        )
                    }
                    if (newer) {
                        if (rel.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                rel.notes.take(1500),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 8,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        when {
                            downloading -> {
                                Text(
                                    if (progress >= 0) tr(ctx, "下載中 $progress%", "Downloading $progress%", "下载中 $progress%")
                                    else tr(ctx, "下載中…", "Downloading…", "下载中…"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { if (progress >= 0) progress / 100f else 0f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                            file != null -> {
                                Button(
                                    onClick = {
                                        val f = file
                                        if (f != null) {
                                            if (Updater.canInstall(ctx)) Updater.install(ctx, f)
                                            else Updater.openInstallPermissionSettings(ctx)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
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
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> {
                                Button(
                                    onClick = {
                                        if (!Updater.canInstall(ctx)) {
                                            Updater.openInstallPermissionSettings(ctx)
                                        } else {
                                            startDownload(rel)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(tr(ctx, "下載並安裝", "Download & install", "下载并安装"))
                                }
                            }
                        }
                        if (!canInstall) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                tr(
                                    ctx,
                                    "需要允許 HeliTouch「安裝未知應用程式」才能安裝更新。",
                                    "Allow HeliTouch to install unknown apps to install the update.",
                                    "需要允许 HeliTouch“安装未知应用”才能安装更新。"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { Updater.openInstallPermissionSettings(ctx) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(tr(ctx, "開啟安裝權限", "Open install permission", "打开安装权限"))
                            }
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr(
                                ctx,
                                "目前使用的是最新版本。",
                                "You're on the latest version.",
                                "当前使用的是最新版本。"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (rel.htmlUrl.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { Updater.openReleasePage(ctx, rel.htmlUrl) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(tr(ctx, "開啟 Release 頁面", "Open release page", "打开 Release 页面"))
                        }
                    }
                }
            }
        }
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                error ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun ReportSection(ctx: Context, t: Int, refresh: () -> Unit) {
    var crash by remember(t) { mutableStateOf(ErrorReporter.readCrash(ctx)) }
    var lastError by remember(t) { mutableStateOf(ErrorReporter.lastError(ctx)) }

    SectionCard(
        title = tr(ctx, "問題回報", "Problem report", "问题回报"),
        subtitle = tr(
            ctx,
            "遇到裝置不相容、功能異常或 App 閃退時，可一鍵帶入裝置資訊與錯誤內容到 GitHub 開 Issue",
            "If a feature doesn't work on your device or the app crashes, open a GitHub issue with device info and error details in one tap",
            "遇到设备不兼容、功能异常或应用闪退时，可一键带入设备信息与错误内容到 GitHub 开 Issue"
        )
    ) {
        val crashText = crash
        if (crashText != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(
                        tr(ctx, "上次發生閃退", "Last crash", "上次发生闪退"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    val summary = crashText.lineSequence()
                        .firstOrNull { it.contains("Exception") || it.contains("Error") }
                        ?: crashText.lineSequence().firstOrNull().orEmpty()
                    Text(
                        summary.take(200),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                ErrorReporter.openIssue(
                                    ctx,
                                    ErrorReporter.issueTitle(ctx, "[Crash]"),
                                    ErrorReporter.crashReportBody(crashText)
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(tr(ctx, "回報閃退到 GitHub", "Report crash", "回报闪退到 GitHub")) }
                        TextButton(onClick = {
                            ErrorReporter.clearCrash(ctx)
                            crash = null
                            refresh()
                        }) { Text(tr(ctx, "清除", "Dismiss", "清除")) }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        val err = lastError
        if (err != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(
                        tr(ctx, "最近錯誤", "Last error", "最近错误"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${err.tag}：${err.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        err.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                ErrorReporter.openIssue(
                                    ctx,
                                    ErrorReporter.issueTitle(ctx, "[Error] ${err.tag}"),
                                    ErrorReporter.errorReportBody(err, ctx)
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(tr(ctx, "回報此錯誤", "Report this error", "回报此错误")) }
                        TextButton(onClick = {
                            ErrorReporter.clearLastError(ctx)
                            lastError = null
                            refresh()
                        }) { Text(tr(ctx, "清除", "Dismiss", "清除")) }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = {
                    ErrorReporter.openIssue(
                        ctx,
                        ErrorReporter.issueTitle(ctx, "[Bug]"),
                        ErrorReporter.manualReportBody(ctx)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) { Text(tr(ctx, "回報問題到 GitHub", "Report to GitHub", "回报问题到 GitHub")) }
            OutlinedButton(
                onClick = { ErrorReporter.openIssuesPage(ctx) },
                shape = RoundedCornerShape(14.dp)
            ) { Text("Issues") }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tr(
                ctx,
                "會開啟瀏覽器並預填 GitHub Issue（含裝置型號、Android 版本、App 版本與錯誤內容），送出前可再編輯；不會自動上傳任何資料。",
                "Opens the browser with a pre-filled GitHub issue (device model, Android version, app version and error details). You can edit before submitting; nothing is uploaded automatically.",
                "会打开浏览器并预填 GitHub Issue（含设备型号、Android 版本、应用版本与错误内容），提交前可再编辑；不会自动上传任何资料。"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
