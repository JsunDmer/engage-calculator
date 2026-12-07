package com.engage.app.data

import android.content.Context
import android.util.Log
import com.engage.core.SavedRoute
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * 转职方案本地存档：按角色名分键，每个角色独立三套，SharedPreferences 存 JSON。
 * 数据损坏时只清该角色的存档而不是崩溃——存档只是便利数据，丢了可以重配。
 */
class RouteStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    init {
        migrateLegacy()
    }

    fun load(characterName: String): List<SavedRoute> {
        val raw = prefs.getString(keyOf(characterName), null) ?: return emptyList()
        return try {
            json.decodeFromString(ListSerializer(SavedRoute.serializer()), raw)
                .filter { it.stages.isNotEmpty() }
                .take(MAX_SLOTS)
        } catch (e: Exception) {
            Log.w(TAG, "「$characterName」方案存档损坏，已清空", e)
            prefs.edit().remove(keyOf(characterName)).apply()
            emptyList()
        }
    }

    /** 保存到该角色的指定槽位（0..2），返回保存后的完整列表。槽位号大于现有数量时紧凑追加。 */
    fun save(characterName: String, slot: Int, route: SavedRoute): List<SavedRoute> {
        require(slot in 0 until MAX_SLOTS) { "槽位越界: $slot" }
        val slots = load(characterName).toMutableList()
        if (slot < slots.size) slots[slot] = route else slots.add(route)
        persist(characterName, slots)
        return slots
    }

    fun delete(characterName: String, slot: Int): List<SavedRoute> {
        val slots = load(characterName).toMutableList()
        if (slot in slots.indices) {
            slots.removeAt(slot)
            persist(characterName, slots)
        }
        return slots
    }

    private fun persist(characterName: String, slots: List<SavedRoute>) {
        val editor = prefs.edit()
        if (slots.isEmpty()) {
            editor.remove(keyOf(characterName))
        } else {
            editor.putString(keyOf(characterName), json.encodeToString(ListSerializer(SavedRoute.serializer()), slots))
        }
        editor.apply()
    }

    /** v1.7.0 的存档是全局共享三套；按 characterName 归位到各角色名下，只做一次。 */
    private fun migrateLegacy() {
        val raw = prefs.getString(LEGACY_KEY, null) ?: return
        try {
            val legacy = json.decodeFromString(ListSerializer(SavedRoute.serializer()), raw)
            val editor = prefs.edit()
            legacy.filter { it.stages.isNotEmpty() }
                .groupBy { it.characterName }
                .forEach { (name, routes) ->
                    // 角色键已有数据说明用户在新版存过，不覆盖
                    if (prefs.getString(keyOf(name), null) == null) {
                        editor.putString(
                            keyOf(name),
                            json.encodeToString(ListSerializer(SavedRoute.serializer()), routes.take(MAX_SLOTS)),
                        )
                    }
                }
            editor.remove(LEGACY_KEY).apply()
        } catch (e: Exception) {
            Log.w(TAG, "旧版方案存档损坏，跳过迁移", e)
            prefs.edit().remove(LEGACY_KEY).apply()
        }
    }

    companion object {
        const val MAX_SLOTS = 3
        private const val PREFS_NAME = "route_store"
        private const val TAG = "RouteStore"

        /** 旧版本全局共享的键，升级时迁移给对应角色后删除。 */
        private const val LEGACY_KEY = "routes"

        private fun keyOf(characterName: String) = "routes:$characterName"
    }
}