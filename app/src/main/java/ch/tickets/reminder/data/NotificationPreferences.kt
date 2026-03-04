package ch.tickets.reminder.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AlertType {
    LOUD_RING,
    PUSH_NOTIFICATION,
    VIBRATE_ONLY,
    AUTO_OPEN_APP
}

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class NotificationPreferences(private val context: Context) {
    
    companion object {
        val PREF_ALERT_TYPE = stringPreferencesKey("alert_type")
    }

    val alertTypeFlow: Flow<AlertType> = context.dataStore.data
        .map { preferences ->
            val typeString = preferences[PREF_ALERT_TYPE]
            try {
                if (typeString != null) AlertType.valueOf(typeString) else AlertType.LOUD_RING
            } catch (e: Exception) {
                AlertType.LOUD_RING
            }
        }

    suspend fun saveAlertType(alertType: AlertType) {
        context.dataStore.edit { preferences ->
            preferences[PREF_ALERT_TYPE] = alertType.name
        }
    }
}
