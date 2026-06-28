package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PriceAlert
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "had_quant_alerts")

class AlertDataStore(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    
    private val listType = Types.newParameterizedType(List::class.java, PriceAlert::class.java)
    private val adapter = moshi.adapter<List<PriceAlert>>(listType)

    companion object {
        private val ALERTS_KEY = stringPreferencesKey("alerts_json")
        private val SETTINGS_THEME_KEY = stringPreferencesKey("dark_theme_pref")
        private val SETTINGS_SOUND_KEY = stringPreferencesKey("default_sound_pref")
        private val SETTINGS_INTERVAL_KEY = stringPreferencesKey("check_interval_pref")
    }

    // Get all alerts
    val alertsFlow: Flow<List<PriceAlert>> = context.dataStore.data
        .map { preferences ->
            val json = preferences[ALERTS_KEY] ?: "[]"
            try {
                adapter.fromJson(json) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }

    // Save all alerts
    suspend fun saveAlerts(alerts: List<PriceAlert>) {
        val json = adapter.toJson(alerts)
        context.dataStore.edit { preferences ->
            preferences[ALERTS_KEY] = json
        }
    }

    // Add or update an alert
    suspend fun saveAlert(alert: PriceAlert) {
        context.dataStore.edit { preferences ->
            val json = preferences[ALERTS_KEY] ?: "[]"
            val currentAlerts = try {
                adapter.fromJson(json)?.toMutableList() ?: mutableListOf()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            val index = currentAlerts.indexOfFirst { it.id == alert.id }
            if (index != -1) {
                currentAlerts[index] = alert
            } else {
                currentAlerts.add(alert)
            }
            
            preferences[ALERTS_KEY] = adapter.toJson(currentAlerts)
        }
    }

    // Delete an alert
    suspend fun deleteAlert(alertId: String) {
        context.dataStore.edit { preferences ->
            val json = preferences[ALERTS_KEY] ?: "[]"
            val currentAlerts = try {
                adapter.fromJson(json)?.toMutableList() ?: mutableListOf()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            currentAlerts.removeAll { it.id == alertId }
            preferences[ALERTS_KEY] = adapter.toJson(currentAlerts)
        }
    }

    // Toggle active status
    suspend fun toggleAlertActive(alertId: String, isActive: Boolean) {
        context.dataStore.edit { preferences ->
            val json = preferences[ALERTS_KEY] ?: "[]"
            val currentAlerts = try {
                adapter.fromJson(json)?.toMutableList() ?: mutableListOf()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            val index = currentAlerts.indexOfFirst { it.id == alertId }
            if (index != -1) {
                currentAlerts[index] = currentAlerts[index].copy(isActive = isActive)
            }
            preferences[ALERTS_KEY] = adapter.toJson(currentAlerts)
        }
    }

    // App Preferences settings
    val darkThemeFlow: Flow<Boolean> = context.dataStore.data.map { it[SETTINGS_THEME_KEY]?.toBoolean() ?: true }
    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { it[SETTINGS_THEME_KEY] = isDark.toString() }
    }

    val defaultSoundFlow: Flow<String> = context.dataStore.data.map { it[SETTINGS_SOUND_KEY] ?: "ALARM" }
    suspend fun setDefaultSound(sound: String) {
        context.dataStore.edit { it[SETTINGS_SOUND_KEY] = sound }
    }

    val checkIntervalFlow: Flow<Int> = context.dataStore.data.map { it[SETTINGS_INTERVAL_KEY]?.toIntOrNull() ?: 15 }
    suspend fun setCheckInterval(seconds: Int) {
        context.dataStore.edit { it[SETTINGS_INTERVAL_KEY] = seconds.toString() }
    }
}
