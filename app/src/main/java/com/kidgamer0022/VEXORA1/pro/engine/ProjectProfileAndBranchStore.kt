package com.kidgamer0022.VEXORA1.pro.engine

import android.content.Context

/**
 * Local SharedPreferences storage for custom project profiles, per-project branches,
 * project metadata, and crash-session recovery checkpoints.
 */
object ProjectProfileAndBranchStore {
    private const val PREFS_NAME = "vexora_profiles_branches_prefs"
    private const val KEY_CUSTOM_PROFILES = "custom_profiles_json"
    private const val KEY_BRANCHES_PREFIX = "branches_"
    private const val KEY_METADATA_PREFIX = "metadata_"
    private const val KEY_RECOVERY_PREFIX = "recovery_"

    fun loadAllProfiles(context: Context): List<ProjectSpecProfile> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val custom = ProjectProfileAndBranchEngine.decodeCustomProfilesJson(
            prefs.getString(KEY_CUSTOM_PROFILES, null).orEmpty()
        )
        return ProjectProfileAndBranchEngine.builtInProfiles() + custom
    }

    fun saveCustomProfiles(context: Context, allProfiles: List<ProjectSpecProfile>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CUSTOM_PROFILES, ProjectProfileAndBranchEngine.encodeProfilesJson(allProfiles))
            .apply()
    }

    fun loadBranches(context: Context, projectId: String): List<ProjectBranchRecord> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ProjectProfileAndBranchEngine.decodeBranchesJson(
            prefs.getString("$KEY_BRANCHES_PREFIX$projectId", null).orEmpty()
        )
    }

    fun saveBranches(context: Context, projectId: String, branches: List<ProjectBranchRecord>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("$KEY_BRANCHES_PREFIX$projectId", ProjectProfileAndBranchEngine.encodeBranchesJson(branches))
            .apply()
    }

    fun loadMetadata(context: Context, projectId: String): ProjectMetadataRecord {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ProjectProfileAndBranchEngine.decodeMetadataJson(
            prefs.getString("$KEY_METADATA_PREFIX$projectId", null).orEmpty()
        )
    }

    fun saveMetadata(context: Context, projectId: String, metadata: ProjectMetadataRecord) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("$KEY_METADATA_PREFIX$projectId", ProjectProfileAndBranchEngine.encodeMetadataJson(metadata))
            .apply()
    }

    fun loadCheckpoint(context: Context, projectId: String): RecoveryCheckpoint? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return ProjectProfileAndBranchEngine.decodeCheckpointJson(
            prefs.getString("$KEY_RECOVERY_PREFIX$projectId", null).orEmpty()
        )
    }

    fun saveCheckpoint(context: Context, checkpoint: RecoveryCheckpoint) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(
                "$KEY_RECOVERY_PREFIX${checkpoint.projectId}",
                ProjectProfileAndBranchEngine.encodeCheckpointJson(checkpoint)
            )
            .apply()
    }

    fun clearCheckpoint(context: Context, projectId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_RECOVERY_PREFIX$projectId").apply()
    }
}
