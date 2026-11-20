package sg.maksim.robot.workcell.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import sg.maksim.robot.workcell.domain.model.DashboardSettings
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DashboardPreferencesImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : DashboardPreferences {
        override val dashboard: Flow<DashboardSettings> =
            dataStore.data.map { prefs ->
                val ip = prefs[IP_ADDRESS_KEY] ?: DashboardSettings.DEFAULT.ipAddress
                val port = prefs[PORT_KEY] ?: DashboardSettings.DEFAULT.port
                DashboardSettings(ipAddress = ip, port = port)
            }

        override suspend fun setDashboard(settings: DashboardSettings) {
            dataStore.edit { prefs ->
                prefs[IP_ADDRESS_KEY] = settings.ipAddress
                prefs[PORT_KEY] = settings.port
            }
        }

        private companion object {
            val IP_ADDRESS_KEY = stringPreferencesKey("dashboard_ip_address")
            val PORT_KEY = intPreferencesKey("dashboard_port")
        }
    }
