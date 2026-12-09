package com.heating.repair.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.heating.repair.model.TicketStatus
import com.heating.repair.parse.CommunityRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class AppSettings(
    val communities: List<String>,
    val defaultStatus: TicketStatus
) {
    companion object {
        val Default = AppSettings(
            communities = CommunityRegistry.DEFAULT_COMMUNITIES,
            defaultStatus = TicketStatus.UNDONE
        )
    }
}

class SettingsRepository(private val context: Context) {

    private val communitiesKey = stringPreferencesKey("communities")
    private val defaultStatusKey = stringPreferencesKey("default_status")

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val communities = prefs[communitiesKey]
            ?.split('\n')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.takeIf { it.isNotEmpty() }
            ?: CommunityRegistry.DEFAULT_COMMUNITIES
        val status = TicketStatus.fromLabel(prefs[defaultStatusKey])
        AppSettings(communities, status)
    }

    suspend fun setCommunities(communities: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[communitiesKey] = communities
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString("\n")
        }
    }

    /** 批量补新增小区（解析到陌生小区时自动调用） */
    suspend fun addCommunities(names: List<String>) {
        val pending = names.map { it.trim() }.filter { it.isNotEmpty() }
        if (pending.isEmpty()) return
        context.dataStore.edit { prefs ->
            val existing = prefs[communitiesKey]
                ?.split('\n')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: CommunityRegistry.DEFAULT_COMMUNITIES
            val merged = (existing + pending).distinct()
            prefs[communitiesKey] = merged.joinToString("\n")
        }
    }

    suspend fun setDefaultStatus(status: TicketStatus) {
        context.dataStore.edit { prefs ->
            prefs[defaultStatusKey] = status.label
        }
    }
}
