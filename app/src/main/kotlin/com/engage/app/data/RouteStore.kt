package com.engage.app.data

import android.content.Context
import android.util.Log
import com.engage.core.SavedRoute
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * 转职方案本地存档：最多三套，SharedPreferences 存 JSON。
 * 数据损坏时清空重来而不是崩溃——存档只是便利数据，丢了可以重配。
 */
class RouteStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): List<SavedRoute> {
        val raw = prefs.getString(KEY_ROUTES, null) ?: return emptyList()
        return try {
            json.decodeFromString(ListSerializer(SavedRoute.serializer()), raw)
                .filter { it.stages.isNotEmpty() }
                .take(MAX_SLOTS)
        } catch (e: Exception) {
            Log.w(TAG, "方案存档损坏，已清空", e)
            prefs.edit().remove(KEY_ROUTES).apply()
            emptyList()
        }
    }

    /** 保存到指定槽位（0..2），返回保存后的完整列表。槽位号大于现有数量时紧凑追加。 */
    fun save(slot: Int, route: SavedRoute): List<SavedRoute> {
        require(slot in 0 until MAX_SLOTS) { "槽位越界: $slot" }
        val slots = load().toMutableList()
        if (slot < slots.size) slots[slot] = route else slots.add(route)
        persist(slots)
        return slots
    }

    fun delete(slot: Int): List<SavedRoute> {
        val slots = load().toMutableList()
        if (slot in slots.indices) {
            slots.removeAt(slot)
            persist(slots)
        }
        return slots
    }

    private fun persist(slots: List<SavedRoute>) {
        prefs.edit()
            .putString(KEY_ROUTES, json.encodeToString(ListSerializer(SavedRoute.serializer()), slots))
            .apply()
    }

    companion object {
        const val MAX_SLOTS = 3
        private const val PREFS_NAME = "route_store"
        private const val KEY_ROUTES = "routes"
        private const val TAG = "RouteStore"
    }
}