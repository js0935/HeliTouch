// 禾秝軟體開發團隊 代碼:js0935
package com.helitouch.pad

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SectionTitle(text: String) {
    Spacer(Modifier.height(18.dp))
    Text(text, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(4.dp))
}

@Composable
fun <T> ChoiceDropdown(
    text: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled) {
            Text(text, maxLines = 2)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** 可排序、可增刪的動作清單編輯器（快捷面板、徑向選單共用） */
@Composable
fun ActionListEditor(
    ctx: Context,
    items: List<PadAction>,
    max: Int,
    onChange: (List<PadAction>) -> Unit
) {
    items.forEachIndexed { idx, a ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(a.label(ctx), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(
                onClick = {
                    val m = items.toMutableList()
                    val v = m.removeAt(idx)
                    m.add(idx - 1, v)
                    onChange(m)
                },
                enabled = idx > 0,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.widthIn(min = 32.dp)
            ) { Text("↑") }
            TextButton(
                onClick = {
                    val m = items.toMutableList()
                    val v = m.removeAt(idx)
                    m.add(idx + 1, v)
                    onChange(m)
                },
                enabled = idx < items.lastIndex,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.widthIn(min = 32.dp)
            ) { Text("↓") }
            TextButton(
                onClick = { onChange(items - a) },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.widthIn(min = 32.dp)
            ) { Text("✕") }
        }
    }
    if (items.isEmpty()) {
        Text(
            tr(ctx, "尚未加入任何項目", "No items yet", "尚未添加任何项目"),
            style = MaterialTheme.typography.bodySmall
        )
    }
    val available = PadAction.values().filter { it != PadAction.NONE && it !in items }
    if (items.size < max && available.isNotEmpty()) {
        ChoiceDropdown(
            text = tr(
                ctx,
                "＋ 新增動作（${items.size}/$max）",
                "+ Add action (${items.size}/$max)",
                "＋ 添加动作（${items.size}/$max）"
            ),
            options = available.map { it to it.label(ctx) },
            onSelect = { onChange(items + it) }
        )
    } else {
        Text(
            tr(ctx, "已達上限 $max 項", "Limit of $max items reached", "已达上限 $max 项"),
            style = MaterialTheme.typography.bodySmall
        )
    }
}
