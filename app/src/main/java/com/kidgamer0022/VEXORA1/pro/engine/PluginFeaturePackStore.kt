package com.kidgamer0022.VEXORA1.pro.engine

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local SharedPreferences store for enabled/installed built-in plugins (1,000 plugins).
 * Persists state as a compact 1,000-character bitmask string (~1 KB) for instant startup
 * and zero StringSet mutation overhead. Core plugins are always preserved as enabled.
 */
object PluginFeaturePackStore {
    private const val PREFS_NAME = "vexora_plugin_packs_prefs"
    private const val KEY_ENABLED_BITMASK_V1000 = "enabled_plugins_bitmask_v1000"
    private const val KEY_INITIALIZED_V1000 = "plugins_initialized_v1000_core_default"

    private val _enabledPackIds = MutableStateFlow(PluginFeaturePackEngine.defaultEnabledIds)
    val enabledPackIds: StateFlow<Set<String>> = _enabledPackIds.asStateFlow()

    fun load(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = if (!prefs.getBoolean(KEY_INITIALIZED_V1000, false)) {
            val defaults = PluginFeaturePackEngine.defaultEnabledIds
            prefs.edit()
                .putBoolean(KEY_INITIALIZED_V1000, true)
                .putString(KEY_ENABLED_BITMASK_V1000, PluginFeaturePackEngine.encodeEnabledBitmask(defaults))
                .apply()
            defaults
        } else {
            val mask = prefs.getString(KEY_ENABLED_BITMASK_V1000, null)
            PluginFeaturePackEngine.decodeEnabledBitmask(mask)
        }
        _enabledPackIds.value = loaded
        return loaded
    }

    fun save(context: Context, packIds: Set<String>): Set<String> {
        val sanitized = PluginFeaturePackEngine.sanitizeEnabledIds(packIds)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INITIALIZED_V1000, true)
            .putString(KEY_ENABLED_BITMASK_V1000, PluginFeaturePackEngine.encodeEnabledBitmask(sanitized))
            .apply()
        _enabledPackIds.value = sanitized
        return sanitized
    }

    fun toggle(context: Context, packId: String): Set<String> {
        val updated = PluginFeaturePackEngine.togglePack(_enabledPackIds.value, packId)
        return save(context, updated)
    }

    fun toggleSuite(context: Context, suiteId: String, enable: Boolean): Set<String> {
        val updated = PluginFeaturePackEngine.toggleSuite(_enabledPackIds.value, suiteId, enable)
        return save(context, updated)
    }

    fun enableAll(context: Context): Set<String> = save(context, PluginFeaturePackEngine.enableAll())

    fun coreOnly(context: Context): Set<String> = save(context, PluginFeaturePackEngine.coreOnly())

    fun isEnabled(packId: String): Boolean = PluginFeaturePackEngine.isPackEnabled(_enabledPackIds.value, packId)
}
