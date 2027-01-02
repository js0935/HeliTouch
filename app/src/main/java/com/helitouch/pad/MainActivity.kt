// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay

private val LightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E7FF),
    onPrimaryContainer = Color(0xFF0A2A52),
    secondary = Color(0xFF00796B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE6F4),
    onSecondaryContainer = Color(0xFF1B2A3E),
    tertiary = Color(0xFF5C4DB1),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE4DEFF),
    onTertiaryContainer = Color(0xFF1B1250),
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF141A22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141A22),
    surfaceVariant = Color(0xFFE9EEF6),
    onSurfaceVariant = Color(0xFF566170),
    outline = Color(0xFF9AA6B5),
    outlineVariant = Color(0xFFD6DEE8),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF90C2FF),
    onPrimary = Color(0xFF00315B),
    primaryContainer = Color(0xFF17497F),
    onPrimaryContainer = Color(0xFFD5E6FF),
    secondary = Color(0xFF7FD3C4),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF2A3648),
    onSecondaryContainer = Color(0xFFD6E2F5),
    tertiary = Color(0xFFC9BEFF),
    onTertiary = Color(0xFF2E2168),
    tertiaryContainer = Color(0xFF45398A),
    onTertiaryContainer = Color(0xFFE7E0FF),
    background = Color(0xFF0E131A),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF161C25),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1F2732),
    onSurfaceVariant = Color(0xFFA9B5C4),
    outline = Color(0xFF7A8797),
    outlineVariant = Color(0xFF2C3744),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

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
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val ctrl = WindowCompat.getInsetsController(window, view)
                    ctrl.isAppearanceLightStatusBars = !dark
                    ctrl.isAppearanceLightNavigationBars = !dark
                }
            }
            MaterialTheme(colorScheme = if (dark) DarkColors else LightColors) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Screen(t, dark)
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
        // 測試回報流程用（僅 debug build）
        if (name == "TEST_CRASH") throw RuntimeException("HeliTouch test crash for issue reporter")
        if (name == "TEST_ERROR") {
            ErrorReporter.record(this, "test", "simulated incompatible device error")
            return
        }
        if (name == "TEST_REPORT") {
            ErrorReporter.openIssue(this, ErrorReporter.issueTitle(this, "[Bug]"), ErrorReporter.manualReportBody(this))
            return
        }
        val action = runCatching { PadAction.valueOf(name) }.getOrNull() ?: return
        android.util.Log.d("HeliTouch", "test_action=$action")
        ActionExecutor.perform(this, action)
    }

    private fun startOverlay() {
        ContextCompat.startForegroundService(this, Intent(this, OverlayService::class.java))
    }

    @Composable
    private fun Screen(t: Int, dark: Boolean) {
        val ctx = this
        val refresh: () -> Unit = { tick++ }
        var checks by remember { mutableStateOf(Diagnostics.run(ctx)) }
        // 設定頁在前景時每 1.5 秒重查狀態（無障礙連線、權限授權可能在使用者返回後才生效）
        LaunchedEffect(Unit) {
            while (true) {
                delay(1500)
                if (AppState.mainVisible) {
                    val c = Diagnostics.run(ctx)
                    if (c != checks) checks = c
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { HeroHeader(t, dark) }
            item { StatusCard(checks, refresh) }
            item { UpdateSection(ctx, t, refresh) }
            item { ReportSection(ctx, t, refresh) }
            item { AppearanceSection(ctx, t, refresh) }
            item { ActionsSection(ctx, t, refresh) }
            item { PanelSection(ctx, t, refresh) }
            item { RadialSection(ctx, t, refresh) }
            item { AutomationSection(ctx, t, refresh) }
            item { ProfilesSection(ctx, t, refresh) }
            item { BackupSection(ctx, t, refresh) }
            item { Footer(t) }
        }
    }

    @Composable
    private fun HeroHeader(t: Int, dark: Boolean) {
        val ctx = this
        val version = remember(t) { Updater.currentVersion(ctx) }
        val colors = if (dark) {
            listOf(Color(0xFF0D3B8F), Color(0xFF1565C0), Color(0xFF3F3D9E))
        } else {
            listOf(Color(0xFF1565C0), Color(0xFF1E88E5), Color(0xFF5C6BC0))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(colors))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "HeliTouch",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(
                            ctx,
                            "懸浮五向按鈕 · 7 種觸發 · 31 種動作",
                            "Floating five-way pad · 7 triggers · 31 actions",
                            "悬浮五向按钮 · 7 种触发 · 31 种动作"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                "v$version",
                                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "禾秝軟體開發團隊 代碼:js0935",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                PadBadge()
            }
        }
    }

    @Composable
    private fun PadBadge() {
        Canvas(Modifier.size(82.dp)) {
            val c = center
            val r = size.minDimension / 2f
            drawCircle(Color.White.copy(alpha = 0.16f), radius = r, center = c)
            drawCircle(Color.White.copy(alpha = 0.95f), radius = r, center = c, style = Stroke(width = 2.5.dp.toPx()))
            drawCircle(Color.White, radius = 5.dp.toPx(), center = c)
            val d = r * 0.56f
            val dot = 4.2.dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.9f), radius = dot, center = Offset(c.x, c.y - d))
            drawCircle(Color.White.copy(alpha = 0.9f), radius = dot, center = Offset(c.x, c.y + d))
            drawCircle(Color.White.copy(alpha = 0.9f), radius = dot, center = Offset(c.x - d, c.y))
            drawCircle(Color.White.copy(alpha = 0.9f), radius = dot, center = Offset(c.x + d, c.y))
        }
    }

    @Composable
    private fun StatusCard(checks: List<Diagnostics.Check>, refresh: () -> Unit) {
        val ctx = this
        val pending = checks.count { !it.ok }
        SectionCard(
            title = tr(ctx, "系統狀態", "System status", "系统状态"),
            subtitle = if (pending == 0) {
                tr(
                    ctx,
                    "所有項目正常，懸浮球可以正常使用",
                    "Everything looks good — the pad is ready",
                    "所有项目正常，悬浮球可以正常使用"
                )
            } else {
                tr(
                    ctx,
                    "有 $pending 項需要處理，點右側按鈕前往設定",
                    "$pending item(s) need attention — tap the button to fix",
                    "有 $pending 项需要处理，点右侧按钮前往设置"
                )
            }
        ) {
            checks.forEachIndexed { idx, c ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (c.ok) Color(0xFF2E9E6B) else MaterialTheme.colorScheme.error
                            )
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            c.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            c.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!c.ok) {
                        Spacer(Modifier.width(6.dp))
                        when (c.id) {
                            "notif" -> {
                                TextButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= 33) {
                                            ctx.requestPermissions(
                                                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100
                                            )
                                        } else {
                                            ctx.startActivity(
                                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                                    .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                            )
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text(tr(ctx, "允許", "Allow", "允许")) }
                            }
                            "host" -> {
                                TextButton(
                                    onClick = {
                                        ContextCompat.startForegroundService(
                                            ctx, Intent(ctx, OverlayService::class.java)
                                        )
                                        refresh()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text(tr(ctx, "啟動", "Start", "启动")) }
                            }
                            else -> {
                                val fix = fixIntent(ctx, c.id)
                                if (fix != null) {
                                    TextButton(
                                        onClick = { ctx.startActivity(fix) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text(tr(ctx, "設定", "Fix", "设置")) }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        ContextCompat.startForegroundService(
                            ctx, Intent(ctx, OverlayService::class.java)
                        )
                        refresh()
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(tr(ctx, "啟動懸浮球", "Start pad", "启动悬浮球"))
                }
                OutlinedButton(
                    onClick = {
                        ctx.stopService(Intent(ctx, OverlayService::class.java))
                        refresh()
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) { Text(tr(ctx, "停止", "Stop", "停止")) }
                TextButton(
                    onClick = {
                        ctx.startService(
                            Intent(ctx, OverlayService::class.java)
                                .setAction(OverlayService.ACTION_RESET_POSITION)
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) { Text(tr(ctx, "重置位置", "Reset position", "重置位置")) }
            }
        }
    }

    private fun fixIntent(ctx: Context, id: String): Intent? = when (id) {
        "overlay" -> Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${ctx.packageName}")
        )
        "a11y_setting", "a11y_conn" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        "write_settings" -> Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${ctx.packageName}")
        )
        "dnd" -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        else -> null
    }

    @Composable
    private fun Footer(t: Int) {
        val ctx = this
        val version = remember(t) { Updater.currentVersion(ctx) }
        Column(
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "HeliTouch v$version",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "禾秝軟體開發團隊 代碼:js0935",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}
