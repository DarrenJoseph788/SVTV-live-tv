package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "streamvault_prefs")

enum class LaunchDestination(val label: String) {
    COUNTRIES("Countries"),
    FAVOURITES("Favourites")
}

data class UserPrefsSnapshot(
    val lastCountryCode: String? = null,
    val launchDestination: LaunchDestination = LaunchDestination.COUNTRIES,
    val channelChangesSinceAd: Int = 0,
    val lastInterstitialShownAtMs: Long = 0L,
    val iptvOrgEnabled: Boolean = true,
    val famelackEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_COUNTRY_CODE = stringPreferencesKey("last_country_code")
        val LAUNCH_DESTINATION = stringPreferencesKey("launch_destination")
        val CHANNEL_CHANGES_SINCE_AD = intPreferencesKey("channel_changes_since_ad")
        val LAST_INTERSTITIAL_AT_MS = longPreferencesKey("last_interstitial_at_ms")
        val SOURCE_IPTV_ORG_ENABLED = booleanPreferencesKey("source_iptv_org_enabled")
        val SOURCE_FAMELACK_ENABLED = booleanPreferencesKey("source_famelack_enabled")
    }

    val prefsFlow: Flow<UserPrefsSnapshot> = context.dataStore.data.map { prefs ->
        val launchName = prefs[Keys.LAUNCH_DESTINATION] ?: LaunchDestination.COUNTRIES.name
        val launchDestination = runCatching { LaunchDestination.valueOf(launchName) }
            .getOrDefault(LaunchDestination.COUNTRIES)
        UserPrefsSnapshot(
            lastCountryCode = prefs[Keys.LAST_COUNTRY_CODE],
            launchDestination = launchDestination,
            channelChangesSinceAd = prefs[Keys.CHANNEL_CHANGES_SINCE_AD] ?: 0,
            lastInterstitialShownAtMs = prefs[Keys.LAST_INTERSTITIAL_AT_MS] ?: 0L,
            iptvOrgEnabled = prefs[Keys.SOURCE_IPTV_ORG_ENABLED] ?: true,
            famelackEnabled = prefs[Keys.SOURCE_FAMELACK_ENABLED] ?: true
        )
    }

    suspend fun getSnapshotOnce(): UserPrefsSnapshot = prefsFlow.first()

    suspend fun setLastCountryCode(code: String) {
        context.dataStore.edit { it[Keys.LAST_COUNTRY_CODE] = code.uppercase() }
    }

    suspend fun setLaunchDestination(destination: LaunchDestination) {
        context.dataStore.edit { it[Keys.LAUNCH_DESTINATION] = destination.name }
    }

    suspend fun setAdFrequencyState(channelChanges: Int, lastShownAtMs: Long) {
        context.dataStore.edit {
            it[Keys.CHANNEL_CHANGES_SINCE_AD] = channelChanges
            it[Keys.LAST_INTERSTITIAL_AT_MS] = lastShownAtMs
        }
    }

    suspend fun setIptvOrgEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOURCE_IPTV_ORG_ENABLED] = enabled }
    }

    suspend fun setFamelackEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOURCE_FAMELACK_ENABLED] = enabled }
    }
}
