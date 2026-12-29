package com.kidgamer0022.VEXORA1.pro.engine

import android.content.Context

/**
 * Local SharedPreferences storage for user-defined workflow macros and execution logs.
 */
object WorkflowMacroStore {
    private const val PREFS_NAME = "vexora_workflow_macros_prefs"
    private const val KEY_MACROS_JSON = "macros_json"
    private const val KEY_LOG_JSON = "execution_log_json"

    fun loadMacros(context: Context): List<WorkflowMacro> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_MACROS_JSON, null)
        if (raw == null) {
            val defaults = WorkflowMacroEngine.builtInStarterMacros()
            saveMacros(context, defaults)
            return defaults
        }
        val decoded = WorkflowMacroEngine.decodeMacrosJson(raw)
        return decoded
    }

    fun saveMacros(context: Context, macros: List<WorkflowMacro>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MACROS_JSON, WorkflowMacroEngine.encodeMacrosJson(macros)).apply()
    }

    fun loadLog(context: Context): List<MacroExecutionLogEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LOG_JSON, null).orEmpty()
        return WorkflowMacroEngine.decodeLogJson(raw)
    }

    fun saveLog(context: Context, entries: List<MacroExecutionLogEntry>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LOG_JSON, WorkflowMacroEngine.encodeLogJson(entries)).apply()
    }
}
