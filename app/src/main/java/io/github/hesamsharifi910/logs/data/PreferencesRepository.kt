package io.github.hesamsharifi910.logs.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.logsDataStore: DataStore<Preferences> by preferencesDataStore(name = "logs_prefs")

class PreferencesRepository(private val context: Context) {
  private val languageKey = stringPreferencesKey("app_language")
  private val usageCheckpointKey = longPreferencesKey("usage_last_checkpoint_ms")
  private val expectedActiveKey = booleanPreferencesKey("monitoring_expected_active")
  private val autoScrollKey = booleanPreferencesKey("terminal_auto_scroll")

  val languageFlow: Flow<AppLanguage> = context.logsDataStore.data.map { prefs ->
    AppLanguage.fromCode(prefs[languageKey])
  }

  val autoScrollFlow: Flow<Boolean> = context.logsDataStore.data.map { prefs ->
    prefs[autoScrollKey] ?: true
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.logsDataStore.edit { prefs ->
      prefs[languageKey] = language.code
    }
  }

  suspend fun getUsageCheckpointMs(): Long {
    return context.logsDataStore.data.first()[usageCheckpointKey] ?: 0L
  }

  suspend fun setUsageCheckpointMs(timestampMillis: Long) {
    context.logsDataStore.edit { prefs ->
      prefs[usageCheckpointKey] = timestampMillis
    }
  }

  suspend fun isMonitoringExpectedActive(): Boolean {
    return context.logsDataStore.data.first()[expectedActiveKey] ?: false
  }

  suspend fun setMonitoringExpectedActive(active: Boolean) {
    context.logsDataStore.edit { prefs ->
      prefs[expectedActiveKey] = active
    }
  }

  suspend fun setAutoScroll(enabled: Boolean) {
    context.logsDataStore.edit { prefs ->
      prefs[autoScrollKey] = enabled
    }
  }
}
