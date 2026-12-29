package com.kidgamer0022.VEXORA1.pro.engine

import android.content.Context

/**
 * Local SharedPreferences persistence for per-project chapters, beat markers, and review notes.
 */
object ReviewMarkersStore {
    private const val PREFS_NAME = "vexora_review_markers_prefs"
    private const val KEY_PREFIX = "markers_"

    fun load(context: Context, projectId: String): List<ReviewMarkerItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_PREFIX$projectId", null).orEmpty()
        return ReviewMarkersEngine.decodeRawArray(raw)
    }

    fun save(context: Context, projectId: String, items: List<ReviewMarkerItem>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("$KEY_PREFIX$projectId", ReviewMarkersEngine.encodeRawArray(items))
            .apply()
    }
}
