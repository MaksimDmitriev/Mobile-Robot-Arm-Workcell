package sg.maksim.robot.workcell.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import javax.inject.Inject
import javax.inject.Singleton

interface ConnectionPreferences {
    val connection: Flow<RobotConnectionSettings>

    suspend fun setConnection(settings: RobotConnectionSettings)
}

@Singleton
class ConnectionPreferencesImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : ConnectionPreferences {
        override val connection: Flow<RobotConnectionSettings> =
            dataStore.data.map { prefs ->
                val ip = prefs[IP_ADDRESS_KEY] ?: RobotConnectionSettings.DEFAULT.ipAddress
                val port = prefs[PORT_KEY] ?: RobotConnectionSettings.DEFAULT.port
                RobotConnectionSettings(ipAddress = ip, port = port)
            }

        override suspend fun setConnection(settings: RobotConnectionSettings) {
            dataStore.edit { prefs ->
                prefs[IP_ADDRESS_KEY] = settings.ipAddress
                prefs[PORT_KEY] = settings.port
            }
        }

        private companion object {
            private const val IP_ADDRESS_KEY_NAME = "robot_ip_address"
            private const val PORT_KEY_NAME = "robot_port"

            val IP_ADDRESS_KEY = stringPreferencesKey(IP_ADDRESS_KEY_NAME)
            val PORT_KEY = intPreferencesKey(PORT_KEY_NAME)
        }
    }
