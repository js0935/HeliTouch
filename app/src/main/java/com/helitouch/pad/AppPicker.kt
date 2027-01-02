// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(val pkg: String, val label: String)

@Volatile
private var cachedApps: List<AppEntry>? = null
@Volatile
private var cachedAppsAt = 0L

/** 取得所有可從桌面啟動的 App（排除自己），依名稱排序；短時間內重用以避免重複查詢卡頓 */
fun loadLaunchableApps(ctx: Context): List<AppEntry> {
    val c = cachedApps
    val now = android.os.SystemClock.uptimeMillis()
    if (c != null && now - cachedAppsAt in 0..30_000) return c
    val t0 = now
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val list = try {
        pm.queryIntentActivities(intent, 0)
    } catch (t: Throwable) {
        emptyList()
    }
    val res = list.mapNotNull { ri ->
        val ai = ri.activityInfo ?: return@mapNotNull null
        val pkg = ai.packageName
        if (pkg == ctx.packageName) null
        else AppEntry(pkg, ri.loadLabel(pm).toString())
    }.distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
    cachedApps = res
    cachedAppsAt = android.os.SystemClock.uptimeMillis()
    android.util.Log.d("HeliTouch", "loadLaunchableApps ${res.size} apps in ${cachedAppsAt - t0}ms")
    return res
}

/** Compose 用：在背景執行緒查詢 App 清單，不卡設定頁第一幀 */
@Composable
fun rememberLaunchableApps(ctx: Context): List<AppEntry> {
    val state = produceState(initialValue = cachedApps ?: emptyList(), ctx) {
        value = withContext(Dispatchers.IO) { loadLaunchableApps(ctx) }
    }
    return state.value
}

@Composable
fun AppPickerDialog(
    title: String,
    apps: List<AppEntry>,
    multi: Boolean,
    initialSelected: Set<String>,
    cancelText: String,
    confirmText: String,
    emptyText: String,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit
) {
    var selected by remember { mutableStateOf(initialSelected) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                if (apps.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            emptyText,
                            Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                LazyColumn(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(apps, key = { it.pkg }) { app ->
                        val checked = app.pkg in selected
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (multi) {
                                        selected = if (checked) selected - app.pkg else selected + app.pkg
                                    } else {
                                        onConfirm(setOf(app.pkg))
                                    }
                                }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (multi) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Spacer(Modifier.height(0.dp))
                                }
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .padding(start = if (multi) 6.dp else 4.dp)
                                ) {
                                    Text(
                                        app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        app.pkg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!multi) {
                                    Text(
                                        "›",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text(cancelText) }
                    if (multi) {
                        Spacer(Modifier.height(0.dp))
                        Button(
                            onClick = { onConfirm(selected) },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("$confirmText (${selected.size})") }
                    }
                }
            }
        }
    }
}
