package com.kidgamer0022.VEXORA1.pro.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local SharedPreferences store for Command Palette v1.8 custom aliases and recent command history.
 */
object CommandPreferencesStore {
    private const val PREFS_NAME = "vexora_command_palette_prefs"
    private const val KEY_ALIASES_JSON = "custom_aliases_json"
    private const val KEY_RECENTS_JSON = "recent_command_ids_json"

    fun loadAliases(context: Context): Map<String, List<String>> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ALIASES_JSON, null).orEmpty()
        return decodeAliasesJson(raw)
    }

    fun saveAliases(context: Context, aliases: Map<String, List<String>>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ALIASES_JSON, encodeAliasesJson(aliases)).apply()
    }

    fun loadRecents(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECENTS_JSON, null).orEmpty()
        return decodeRecentsJson(raw)
    }

    fun saveRecents(context: Context, recents: List<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_RECENTS_JSON, encodeRecentsJson(recents)).apply()
    }

    fun encodeAliasesJson(aliases: Map<String, List<String>>): String {
        val obj = JSONObject()
        aliases.forEach { (actionId, list) ->
            val cleaned = list.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (cleaned.isNotEmpty()) {
                val arr = JSONArray()
                cleaned.forEach { arr.put(it) }
                obj.put(actionId, arr)
            }
        }
        return obj.toString()
    }

    fun decodeAliasesJson(raw: String): Map<String, List<String>> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, List<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = obj.optJSONArray(key) ?: continue
                val values = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value.isNotEmpty()) values.add(value)
                }
                if (values.isNotEmpty()) result[key] = values.distinct()
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun encodeRecentsJson(recents: List<String>): String {
        val arr = JSONArray()
        recents.filter { it.isNotBlank() }.distinct().take(10).forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeRecentsJson(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "").trim()
                    if (id.isNotEmpty()) add(id)
                }
            }
        }.getOrDefault(emptyList())
    }
}
