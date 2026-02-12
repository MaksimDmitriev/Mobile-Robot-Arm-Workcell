package sg.maksim.robot.workcell.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import sg.maksim.robot.workcell.domain.model.OperationMode
import javax.inject.Inject
import javax.inject.Singleton

interface ModePreferences {
    val mode: Flow<OperationMode>

    suspend fun setMode(mode: OperationMode)
}

@Singleton
class ModePreferencesImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : ModePreferences {
        override val mode: Flow<OperationMode> =
            dataStore.data.map { prefs ->
                prefs[MODE_KEY]?.let { stored ->
                    runCatching { OperationMode.valueOf(stored) }.getOrDefault(OperationMode.MANUAL)
                } ?: OperationMode.MANUAL
            }

        override suspend fun setMode(mode: OperationMode) {
            dataStore.edit { prefs ->
                prefs[MODE_KEY] = mode.name
            }
        }

        private companion object {
            private const val MODE_KEY_NAME = "robot_mode"
            val MODE_KEY = stringPreferencesKey(MODE_KEY_NAME)
        }
    }
