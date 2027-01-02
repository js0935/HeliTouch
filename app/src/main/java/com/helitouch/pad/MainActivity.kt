// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private var tick by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 測試用（僅 debug build 生效）：adb shell am start -n com.helitouch.pad/.MainActivity --ez autostart true
        if (debuggable && intent?.getBooleanExtra("autostart", false) == true) {
            ContextCompat.startForegroundService(this, Intent(this, OverlayService::class.java))
        }
        if (debuggable) handleTestAction(intent)

        setContent {
            val t = tick
            val ctx = this@MainActivity
            val dark = when (Prefs.theme(ctx)) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    Screen(t)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppState.mainVisible = true
        tick++
    }

    override fun onPause() {
        AppState.mainVisible = false
        super.onPause()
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

    @Composable
    private fun Screen(t: Int) {
        val ctx = this
        val refresh: () -> Unit = { tick++ }
        val checks = remember(t) { Diagnostics.run(ctx) }
        val okTag = tr(ctx, "正常", "OK", "正常")
        val ngTag = tr(ctx, "異常", "NG", "异常")

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                Text(
                    tr(ctx, "HeliTouch 診斷", "HeliTouch diagnostics", "HeliTouch 诊断"),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                checks.forEach { c ->
                    Text(
                        "${if (c.ok) okTag else ngTag}｜${c.name}：${c.detail}",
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
                    }) { Text(tr(ctx, "懸浮窗權限", "Overlay", "悬浮窗权限")) }

                    OutlinedButton(onClick = {
                        ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }) { Text(tr(ctx, "無障礙設定", "Accessibility", "无障碍设置")) }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            ctx.requestPermissions(
                                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100
                            )
                        }
                    }) { Text(tr(ctx, "通知權限", "Notifications", "通知权限")) }

                    OutlinedButton(onClick = {
                        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                    }) { Text(tr(ctx, "勿擾權限", "DND access", "勿扰权限")) }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        ctx.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                Uri.parse("package:${ctx.packageName}")
                            )
                        )
                    }) { Text(tr(ctx, "修改系統設定", "System settings", "修改系统设置")) }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = {
                        ContextCompat.startForegroundService(
                            ctx, Intent(ctx, OverlayService::class.java)
                        )
                        refresh()
                    }) { Text(tr(ctx, "啟動懸浮球", "Start pad", "启动悬浮球")) }

                    OutlinedButton(onClick = {
                        ctx.stopService(Intent(ctx, OverlayService::class.java))
                        refresh()
                    }) { Text(tr(ctx, "停止", "Stop", "停止")) }

                    OutlinedButton(onClick = {
                        ctx.startService(
                            Intent(ctx, OverlayService::class.java)
                                .setAction(OverlayService.ACTION_RESET_POSITION)
                        )
                    }) { Text(tr(ctx, "重置位置", "Reset position", "重置位置")) }
                }
            }

            item { UpdateSection(ctx, t, refresh) }
            item { AppearanceSection(ctx, t, refresh) }
            item { ActionsSection(ctx, t, refresh) }
            item { PanelSection(ctx, t, refresh) }
            item { RadialSection(ctx, t, refresh) }
            item { AutomationSection(ctx, t, refresh) }
            item { ProfilesSection(ctx, t, refresh) }
            item { BackupSection(ctx, t, refresh) }

            item {
                Spacer(Modifier.height(18.dp))
                Text(
                    tr(
                        ctx,
                        "提示：長按懸浮球預設開啟此設定頁；上滑收起後點小點還原；所有設定即時套用。",
                        "Tip: long-press the pad opens these settings; swipe up collapses, tap the dot to restore; settings apply live.",
                        "提示：长按悬浮球默认打开此设置页；上滑收起后点小点还原；所有设置即时生效。"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
