package com.onmyoji.cloner.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CloneEntry(
    val id: String,
    val pkg: String,
    val label: String,
    val slot: Int,
    val userId: Int,
    val createdAt: Long
) {
    val displayName: String get() = if (slot > 0) "$label ${slot + 1}" else label
}

class CloneRepository(context: Context) {
    private val prefs = context.getSharedPreferences("clones", Context.MODE_PRIVATE)

    fun load(): List<CloneEntry> {
        val raw = prefs.getString("items", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                CloneEntry(
                    id = o.getString("id"),
                    pkg = o.getString("pkg"),
                    label = o.getString("label"),
                    slot = o.getInt("slot"),
                    userId = o.getInt("userId"),
                    createdAt = o.getLong("createdAt")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(list: List<CloneEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("pkg", it.pkg)
                    .put("label", it.label)
                    .put("slot", it.slot)
                    .put("userId", it.userId)
                    .put("createdAt", it.createdAt)
            )
        }
        prefs.edit().putString("items", arr.toString()).apply()
    }

    fun nextUserId(): Int {
        val n = prefs.getInt("next_user", 10)
        prefs.edit().putInt("next_user", n + 1).apply()
        return n
    }
}
