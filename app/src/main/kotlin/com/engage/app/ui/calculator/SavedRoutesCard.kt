package com.engage.app.ui.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.engage.app.data.RouteStore
import com.engage.app.ui.common.SectionCard
import com.engage.core.SavedRoute

/**
 * 方案存档卡：最多三套。空槽点击保存当前配置；已存槽点击载入，
 * 覆盖保存与删除都先弹确认，避免误触丢掉已存方案。
 */
@Composable
internal fun SavedRoutesCard(
    savedRoutes: List<SavedRoute>,
    currentSummary: String,
    onSave: (Int) -> Unit,
    onLoad: (Int) -> Unit,
    onDelete: (Int) -> Unit,
) {
    var overwriteSlot by remember { mutableStateOf<Int?>(null) }
    var deleteSlot by remember { mutableStateOf<Int?>(null) }

    SectionCard(title = "方案存档", subtitle = "每个角色独立保存，最多 ${RouteStore.MAX_SLOTS} 套；点击已存方案载入") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (slot in 0 until RouteStore.MAX_SLOTS) {
                val route = savedRoutes.getOrNull(slot)
                if (route == null) {
                    EmptySlotRow(slot, onClick = { onSave(slot) })
                } else {
                    SavedSlotRow(
                        slot = slot,
                        route = route,
                        onLoad = { onLoad(slot) },
                        onOverwrite = { overwriteSlot = slot },
                        onDelete = { deleteSlot = slot },
                    )
                }
            }
        }
    }

    overwriteSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { overwriteSlot = null },
            title = { Text("覆盖方案 ${slot + 1}？") },
            text = { Text("将用当前配置覆盖：\n$currentSummary") },
            confirmButton = {
                TextButton(onClick = { onSave(slot); overwriteSlot = null }) { Text("覆盖保存") }
            },
            dismissButton = {
                TextButton(onClick = { overwriteSlot = null }) { Text("取消") }
            },
        )
    }

    deleteSlot?.let { slot ->
        val route = savedRoutes.getOrNull(slot)
        AlertDialog(
            onDismissRequest = { deleteSlot = null },
            title = { Text("删除方案 ${slot + 1}？") },
            text = { Text(route?.let { routeSummary(it) } ?: "") },
            confirmButton = {
                TextButton(onClick = { onDelete(slot); deleteSlot = null }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteSlot = null }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun EmptySlotRow(slot: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SlotBadge(slot)
        Spacer(Modifier.width(10.dp))
        Text(
            "空槽位 · 点击保存当前配置",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SavedSlotRow(
    slot: Int,
    route: SavedRoute,
    onLoad: () -> Unit,
    onOverwrite: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable(onClick = onLoad)
            .padding(start = 11.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SlotBadge(slot)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                route.characterName + if (route.starGem) " · 星玉" else "",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                route.stages.joinToString(" → ") { "${it.className} ${it.from}→${it.to}" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onOverwrite) {
            Text("覆盖", style = MaterialTheme.typography.labelMedium)
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "删除方案",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SlotBadge(slot: Int) {
    Text(
        "${slot + 1}",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

internal fun routeSummary(route: SavedRoute): String =
    route.characterName + (if (route.starGem) " · 星玉" else "") + "\n" +
        route.stages.joinToString(" → ") { "${it.className} ${it.from}→${it.to}" }