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
        Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 4.dp) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                if (apps.isEmpty()) {
                    Text(emptyText, style = MaterialTheme.typography.bodySmall)
                }
                LazyColumn(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                ) {
                    items(apps, key = { it.pkg }) { app ->
                        val checked = app.pkg in selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (multi) {
                                        selected = if (checked) selected - app.pkg else selected + app.pkg
                                    } else {
                                        onConfirm(setOf(app.pkg))
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (multi) {
                                Checkbox(checked = checked, onCheckedChange = null)
                            }
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(start = if (multi) 4.dp else 0.dp)
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    app.pkg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!multi) {
                                Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(cancelText) }
                    if (multi) {
                        Button(onClick = { onConfirm(selected) }) { Text("$confirmText (${selected.size})") }
                    }
                }
            }
        }
    }
}
