package com.bosz.drawui.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.drawUiPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "drawui_settings"
)

data class StoredPreferences(
    val activeWorkspaceId: String? = null,
    val selectedTargetPackage: String? = null,
    val defaultAnalysisMethod: String = DEFAULT_ANALYSIS_METHOD,
    val preserveImmutableSnapshots: Boolean = true
) {
    companion object {
        const val DEFAULT_ANALYSIS_METHOD: String = "ACCESSIBILITY"
    }
}

class DrawUiPreferencesStore(
    private val dataStore: DataStore<Preferences>
) {
    val preferencesFlow: Flow<StoredPreferences> =
        dataStore.data.map { prefs ->
            StoredPreferences(
                activeWorkspaceId = prefs[KEY_ACTIVE_WORKSPACE_ID],
                selectedTargetPackage = prefs[KEY_SELECTED_TARGET_PACKAGE],
                defaultAnalysisMethod = prefs[KEY_DEFAULT_ANALYSIS_METHOD]
                    ?: StoredPreferences.DEFAULT_ANALYSIS_METHOD,
                preserveImmutableSnapshots = prefs[KEY_PRESERVE_IMMUTABLE_SNAPSHOTS] ?: true
            )
        }

    suspend fun readSnapshot(): StoredPreferences = preferencesFlow.first()

    suspend fun setActiveWorkspaceId(workspaceId: String?) {
        dataStore.edit { prefs ->
            if (workspaceId.isNullOrBlank()) {
                prefs.remove(KEY_ACTIVE_WORKSPACE_ID)
            } else {
                prefs[KEY_ACTIVE_WORKSPACE_ID] = workspaceId
            }
        }
    }

    suspend fun setSelectedTargetPackage(packageName: String?) {
        dataStore.edit { prefs ->
            if (packageName.isNullOrBlank()) {
                prefs.remove(KEY_SELECTED_TARGET_PACKAGE)
            } else {
                prefs[KEY_SELECTED_TARGET_PACKAGE] = packageName
            }
        }
    }

    suspend fun setDefaultAnalysisMethod(method: String) {
        dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_ANALYSIS_METHOD] = method.ifBlank {
                StoredPreferences.DEFAULT_ANALYSIS_METHOD
            }
        }
    }

    companion object {
        private val KEY_ACTIVE_WORKSPACE_ID = stringPreferencesKey("active_workspace_id")
        private val KEY_SELECTED_TARGET_PACKAGE = stringPreferencesKey("selected_target_package")
        private val KEY_DEFAULT_ANALYSIS_METHOD = stringPreferencesKey("default_analysis_method")
        private val KEY_PRESERVE_IMMUTABLE_SNAPSHOTS = booleanPreferencesKey("preserve_immutable_snapshots")

        fun create(context: Context): DrawUiPreferencesStore =
            DrawUiPreferencesStore(context.applicationContext.drawUiPreferencesDataStore)

        fun createForFile(fileProvider: () -> File): DrawUiPreferencesStore =
            DrawUiPreferencesStore(PreferenceDataStoreFactory.create(produceFile = fileProvider))
    }
}
