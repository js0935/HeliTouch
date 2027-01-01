package com.helitouch.pad

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

/** 圓圈顏色預設色票 */
private val PAD_COLOR_PRESETS = intArrayOf(
    0xFF202124.toInt(), // 石墨灰（預設）
    0xFFFFFFFF.toInt(), // 白
    0xFFE53935.toInt(), // 紅
    0xFFFB8C00.toInt(), // 橘
    0xFFFDD835.toInt(), // 黃
    0xFF43A047.toInt(), // 綠
    0xFF00ACC1.toInt(), // 青
    0xFF1E88E5.toInt(), // 藍
    0xFF8E24AA.toInt(), // 紫
    0xFFD81B60.toInt()  // 桃紅
)
private val PAD_COLOR_NAMES = arrayOf("石墨灰", "白", "紅", "橘", "黃", "綠", "青", "藍", "紫", "桃紅")

class MainActivity : ComponentActivity() {

    private var tick by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 測試用（僅 debug build 生效）：adb shell am start -n com.helitouch.pad/.MainActivity --ez autostart true
        if (debuggable && intent?.getBooleanExtra("autostart", false) == true) {
            ContextCompat.startForegroundService(
                this, Intent(this, OverlayService::class.java)
            )
        }
        if (debuggable) handleTestAction(intent)

        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Screen()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tick++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (debuggable && intent.getBooleanExtra("autostart", false)) startOverlay()
        if (debuggable) handleTestAction(intent)
    }

    /** 只有 debuggable build 才開放測試入口，正式版不會有這條路。 */
    private val debuggable: Boolean
        get() = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /**
     * 測試用（debug build）：
     *   adb shell am start -n com.helitouch.pad/.MainActivity -d "heli://test/VOL_UP"
     * 注意：extras 不參與 Intent.filterEquals，Activity 已在頂端時只改 extras 不會觸發 onNewIntent，
     * 所以用 data URI（scheme+path）來區分。
     */
    private fun handleTestAction(intent: Intent?) {
        val name = intent?.getStringExtra("test_action")
            ?: intent?.data?.lastPathSegment
            ?: return
        val action = runCatching { PadAction.valueOf(name) }.getOrNull() ?: return
        android.util.Log.d("HeliTouch", "test_action=$action")
        ActionExecutor.perform(this, action)
    }

    private fun startOverlay() {
        ContextCompat.startForegroundService(this, Intent(this, OverlayService::class.java))
    }

    private fun dirName(d: Direction): String = when (d) {
        Direction.CENTER -> "點擊（中心）"
        Direction.UP -> "向上滑"
        Direction.DOWN -> "向下滑"
        Direction.LEFT -> "向左滑"
        Direction.RIGHT -> "向右滑"
    }

    @Composable
    private fun Screen() {
        val ctx = this
        val t = tick
        val checks = remember(t) { Diagnostics.run(ctx) }
        var editing by remember { mutableStateOf<Direction?>(null) }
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
            saveColor(AndroidColor.HSVToColor(floatArrayOf(h % 360f, s, v)))
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("HeliTouch 診斷", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))

            checks.forEach { c ->
                Text(
                    "${if (c.ok) "OK " else "NG "}${c.name}  ${c.detail}",
                    color = if (c.ok) Color.Unspecified else Color.Red
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    ctx.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${ctx.packageName}")
                        )
                    )
                }) { Text("懸浮窗權限") }

                OutlinedButton(onClick = {
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }) { Text("無障礙設定") }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    if (Build.VERSION.SDK_INT >= 33) {
                        ctx.requestPermissions(
                            arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100
                        )
                    }
                }) { Text("通知權限") }

                OutlinedButton(onClick = {
                    ctx.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    )
                }) { Text("勿擾權限") }
            }

            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    ContextCompat.startForegroundService(
                        ctx, Intent(ctx, OverlayService::class.java)
                    )
                    tick++
                }) { Text("啟動懸浮球") }

                OutlinedButton(onClick = {
                    ctx.stopService(Intent(ctx, OverlayService::class.java))
                    tick++
                }) { Text("停止") }

                OutlinedButton(onClick = {
                    ctx.startService(
                        Intent(ctx, OverlayService::class.java)
                            .setAction(OverlayService.ACTION_RESET_POSITION)
                    )
                }) { Text("重置位置") }
            }

            Spacer(Modifier.height(16.dp))

            Text("外觀", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))

            Text("球大小 ${size}dp", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = size.toFloat(),
                onValueChange = { v ->
                    size = v.toInt()
                    Prefs.setSizeDp(ctx, size)
                },
                valueRange = Prefs.MIN_SIZE.toFloat()..Prefs.MAX_SIZE.toFloat(),
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Text("透明度 ${"%.2f".format(alpha)}", style = MaterialTheme.typography.bodyMedium)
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
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "圓圈顏色  #%06X".format(padColor and 0xFFFFFF),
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
                                .semantics { contentDescription = "顏色：${PAD_COLOR_NAMES[idx]}" }
                                .clickable {
                                    saveColor(c)
                                    val h = FloatArray(3)
                                    AndroidColor.colorToHSV(c, h)
                                    hue = h[0]
                                    sat = h[1]
                                    bri = h[2]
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
            Text("色相 ${hue.toInt()}°", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = hue,
                onValueChange = { v ->
                    hue = v
                    saveHsv(hue, sat, bri)
                },
                valueRange = 0f..360f,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Text("飽和度 ${(sat * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = sat,
                onValueChange = { v ->
                    sat = v
                    saveHsv(hue, sat, bri)
                },
                valueRange = 0f..1f,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Text("亮度 ${(bri * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = bri,
                onValueChange = { v ->
                    bri = v
                    saveHsv(hue, sat, bri)
                },
                valueRange = 0f..1f,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Spacer(Modifier.height(16.dp))

            Text("五向動作", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))

            Direction.values().forEach { dir ->
                val cur = remember(t, dir) { Prefs.action(ctx, dir) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(dirName(dir), Modifier.weight(1f))
                    Box {
                        OutlinedButton(onClick = { editing = dir }) {
                            Text(cur.label)
                        }
                        DropdownMenu(
                            expanded = editing == dir,
                            onDismissRequest = { editing = null }
                        ) {
                            PadAction.values().forEach { a ->
                                DropdownMenuItem(
                                    text = { Text(a.label) },
                                    onClick = {
                                        Prefs.setAction(ctx, dir, a)
                                        editing = null
                                        tick++
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(0.dp))
                    TextButton(onClick = {
                        ActionExecutor.perform(ctx, cur)
                    }) { Text("測") }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "提示：長按懸浮球可回到此設定頁；上滑收起後點小點還原。",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
