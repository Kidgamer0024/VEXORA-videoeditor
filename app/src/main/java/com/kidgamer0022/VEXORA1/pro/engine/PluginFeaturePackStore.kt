package com.kidgamer0022.VEXORA1.pro.engine

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local SharedPreferences store for enabled/installed built-in plugin feature packs.
 * Core packs are always preserved as enabled.
 */
object PluginFeaturePackStore {
    private const val PREFS_NAME = "vexora_plugin_packs_prefs"
    private const val KEY_ENABLED_PACKS = "enabled_pack_ids"
    private const val KEY_INITIALIZED = "packs_initialized_v181_core_default"

    private val _enabledPackIds = MutableStateFlow(PluginFeaturePackEngine.defaultEnabledIds)
    val enabledPackIds: StateFlow<Set<String>> = _enabledPackIds.asStateFlow()

    fun load(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
            val defaults = PluginFeaturePackEngine.defaultEnabledIds
            prefs.edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putStringSet(KEY_ENABLED_PACKS, defaults)
                .apply()
            defaults
        } else {
            val saved = prefs.getStringSet(KEY_ENABLED_PACKS, null) ?: PluginFeaturePackEngine.defaultEnabledIds
            PluginFeaturePackEngine.sanitizeEnabledIds(saved)
        }
        _enabledPackIds.value = loaded
        return loaded
    }

    fun save(context: Context, packIds: Set<String>): Set<String> {
        val sanitized = PluginFeaturePackEngine.sanitizeEnabledIds(packIds)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putStringSet(KEY_ENABLED_PACKS, sanitized)
            .apply()
        _enabledPackIds.value = sanitized
        return sanitized
    }

    fun toggle(context: Context, packId: String): Set<String> {
        val updated = PluginFeaturePackEngine.togglePack(_enabledPackIds.value, packId)
        return save(context, updated)
    }

    fun enableAll(context: Context): Set<String> = save(context, PluginFeaturePackEngine.enableAll())

    fun coreOnly(context: Context): Set<String> = save(context, PluginFeaturePackEngine.coreOnly())

    fun isEnabled(packId: String): Boolean = PluginFeaturePackEngine.isPackEnabled(_enabledPackIds.value, packId)
}
