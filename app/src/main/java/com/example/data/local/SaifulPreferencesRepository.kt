package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.Region
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.saifulDataStore: DataStore<Preferences> by preferencesDataStore(name = "saiful_glory_prefs")

data class PersistedConfig(
    val selectedRegion: Region = Region.BANGLADESH,
    val guildUid: String = "",
    val serverUrl: String = DEFAULT_BACKEND_URL,
    val squadAccountCount: Int = 4,
    val rejoinEnabled: Boolean = true
) {
    companion object {
        const val DEFAULT_BACKEND_URL = "http://127.0.0.1:20000"
    }
}

class SaifulPreferencesRepository(private val context: Context) {

    private object Keys {
        val REGION = stringPreferencesKey("selected_region")
        val GUILD_UID = stringPreferencesKey("guild_uid")
        val SERVER_URL = stringPreferencesKey("server_url")
        val SQUAD_ACCOUNT_COUNT = intPreferencesKey("squad_account_count")
        val REJOIN_ENABLED = booleanPreferencesKey("rejoin_enabled")
    }

    val configFlow: Flow<PersistedConfig> = context.saifulDataStore.data.map { prefs ->
        PersistedConfig(
            selectedRegion = Region.fromCode(prefs[Keys.REGION]) ?: Region.BANGLADESH,
            guildUid = prefs[Keys.GUILD_UID] ?: "",
            serverUrl = prefs[Keys.SERVER_URL]?.takeIf { it.isNotBlank() } ?: PersistedConfig.DEFAULT_BACKEND_URL,
            squadAccountCount = (prefs[Keys.SQUAD_ACCOUNT_COUNT] ?: 4).coerceIn(1, 4),
            rejoinEnabled = prefs[Keys.REJOIN_ENABLED] ?: true
        )
    }

    suspend fun getSnapshot(): PersistedConfig = configFlow.first()

    suspend fun saveRegion(region: Region) {
        context.saifulDataStore.edit { it[Keys.REGION] = region.code }
    }

    suspend fun saveGuildUid(guildUid: String) {
        context.saifulDataStore.edit { it[Keys.GUILD_UID] = guildUid }
    }

    suspend fun saveServerUrl(url: String) {
        context.saifulDataStore.edit { it[Keys.SERVER_URL] = url.trim() }
    }

    suspend fun saveSquadAccountCount(count: Int) {
        context.saifulDataStore.edit { it[Keys.SQUAD_ACCOUNT_COUNT] = count.coerceIn(1, 4) }
    }

    suspend fun saveRejoinEnabled(enabled: Boolean) {
        context.saifulDataStore.edit { it[Keys.REJOIN_ENABLED] = enabled }
    }
}
